package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.DesfazerLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ErroPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Relogio
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RetomarPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.TempoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import kotlin.random.Random

/**
 * Argumento da rota da partida com o nome do [ControleDeTempo]. O `:app` declara a rota com uma
 * propriedade deste nome, e a navegação a entrega no [SavedStateHandle].
 */
const val ARGUMENTO_CONTROLE_DE_TEMPO = "controleDeTempo"

/** Argumento da rota: girar o tabuleiro para quem joga a cada lance (RF-12). */
const val ARGUMENTO_GIRAR = "girarACadaLance"

/** Argumento da rota: continuar a partida em andamento em vez de começar outra (RF-07). */
const val ARGUMENTO_CONTINUAR = "continuar"

/** Id da partida aberta nesta tela, guardado para o processo recriado reabrir a mesma. */
private const val CHAVE_PARTIDA = "partidaId"

/** De quanto em quanto tempo o relógio na tela é atualizado. */
private const val INTERVALO_DO_RELOGIO_MS = 100L

/**
 * Partida em fluxo unidirecional (doc 04): recebe [PartidaIntent], chama os casos de uso do
 * domínio e expõe [uiState]. Não tem regra de xadrez: legalidade, fim e empates vêm do domínio.
 *
 * Modo 2 jogadores no mesmo aparelho (passo 25): opcionalmente gira o tabuleiro para quem joga e
 * usa um [Relogio] com o ritmo escolhido. O relógio só corre com a tela visível
 * ([PartidaIntent.Retomar]) e a partida em andamento.
 *
 * Salvar e retomar (passo 27, RF-07): a partida vem do [repositorio] (a em andamento, a deste id
 * depois de o processo ser recriado, ou uma nova) e é gravada a cada lance, fim e pausa. As
 * gravações passam por um [Mutex], na ordem em que aconteceram. Até a partida carregar, as ações
 * do jogador são ignoradas.
 *
 * Erros esperados (lance ilegal, nada para desfazer) não mudam nada nem mostram mensagem: o
 * jogador nunca é punido por um toque errado (doc 15 §13).
 */
@HiltViewModel
class PartidaViewModel
    @Inject
    constructor(
        private val estadoSalvo: SavedStateHandle,
        private val repositorio: RepositorioDePartidas,
        private val relogioMonotonico: RelogioMonotonico,
    ) : ViewModel() {
        private val jogarLance = JogarLance()
        private val desfazerLance = DesfazerLance()
        private val encerrarPartida = EncerrarPartida()
        private val retomarPartida = RetomarPartida(jogarLance)

        private var controle = ControleDeTempo.doCodigo(estadoSalvo[ARGUMENTO_CONTROLE_DE_TEMPO])
        private var girar: Boolean = estadoSalvo[ARGUMENTO_GIRAR] ?: false
        private var partidaId: Long? = estadoSalvo[CHAVE_PARTIDA]
        private var estado: EstadoPartida = EstadoPartida.doHistorico()
        private var relogio: Relogio? = null
        private var carregada = false
        private var visivel = false
        private var contagem: Job? = null
        private val gravacoes = Mutex()
        private val estadoDaTela = MutableStateFlow(montarUiState())

        /** Estado atual da tela. */
        val uiState: StateFlow<PartidaUiState> = estadoDaTela.asStateFlow()

        init {
            viewModelScope.launch { carregar() }
        }

        /** Trata uma ação do jogador. */
        fun processar(intent: PartidaIntent) {
            when (intent) {
                PartidaIntent.Pausar -> visivel = false
                PartidaIntent.Retomar -> visivel = true
                else -> if (carregada) aplicarIntent(intent) else return
            }
            sincronizarRelogio()
            if (intent != PartidaIntent.Retomar) gravar()
            publicar()
        }

        private fun aplicarIntent(intent: PartidaIntent) {
            when (intent) {
                is PartidaIntent.Jogar -> aplicar(jogarLance(estado, intent.lance)) { it.aposLance(agora()) }
                PartidaIntent.Desfazer -> desfazer()
                is PartidaIntent.Abandonar -> encerrar(Encerramento.Abandonar(intent.cor))
                PartidaIntent.CombinarEmpate -> encerrar(Encerramento.EmpateCombinado)
                is PartidaIntent.PedirEmpate -> encerrar(Encerramento.Reivindicar(intent.reivindicacao))
                PartidaIntent.NovaPartida -> novaPartida()
                PartidaIntent.Pausar, PartidaIntent.Retomar -> Unit
            }
        }

        private fun agora(): Long = relogioMonotonico.agora()

        private fun desfazer() {
            // Desfazer a queda da bandeira traria de volta um relógio zerado, que cairia de novo
            if (estado.resultado is ResultadoPartida.TempoEsgotado) return
            aplicar(desfazerLance(estado)) { it.passarPara(it.vez.oposta, agora()) }
        }

        /** Aplica o [resultado] de um caso de uso e, se deu certo, ajusta o relógio com [noRelogio]. */
        private fun aplicar(
            resultado: Resultado<EstadoPartida, ErroPartida>,
            noRelogio: (Relogio) -> Relogio,
        ) {
            val novo = resultado.valorOuNull() ?: return
            relogio = relogio?.let(noRelogio)
            estado = novo
        }

        private fun encerrar(encerramento: Encerramento) {
            estado = encerrarPartida(estado, encerramento).valorOuNull() ?: return
        }

        /** Começa outra partida com o mesmo ritmo e o mesmo giro; a gravada fica no histórico. */
        private fun novaPartida() {
            prepararNova()
            val dados = paraGravar()
            viewModelScope.launch { gravacoes.withLock { guardarId(repositorio.iniciar(dados)) } }
        }

        private fun prepararNova() {
            estado = EstadoPartida.doHistorico(semente = Random.nextLong())
            relogio = if (controle.temRelogio) Relogio.novo(controle) else null
        }

        /**
         * Abre a partida desta tela: a do id guardado (processo recriado), a em andamento
         * ("Continuar") ou uma nova, gravada antes de qualquer lance.
         */
        private suspend fun carregar() {
            val continuar: Boolean = estadoSalvo[ARGUMENTO_CONTINUAR] ?: false
            val salva = partidaId?.let { repositorio.buscar(it) } ?: if (continuar) repositorio.emAndamento() else null
            val retomada = salva?.let { retomarPartida(it).valorOuNull() }
            if (salva != null && retomada != null) {
                adotar(salva, retomada)
            } else {
                // Sem partida para continuar (ou registro corrompido): começa outra
                prepararNova()
                gravacoes.withLock { guardarId(repositorio.iniciar(paraGravar())) }
            }
            carregada = true
            sincronizarRelogio()
            publicar()
        }

        private fun adotar(
            salva: PartidaSalva,
            retomada: EstadoPartida,
        ) {
            controle = salva.controle
            girar = salva.girar
            estado = retomada
            guardarId(salva.id)
            relogio =
                if (controle.temRelogio) {
                    Relogio(
                        controle = controle,
                        restanteBrancasMs = salva.tempoBrancasMs ?: controle.inicialMs,
                        restantePretasMs = salva.tempoPretasMs ?: controle.inicialMs,
                        vez = retomada.posicao.vez,
                    )
                } else {
                    null
                }
        }

        private fun guardarId(id: Long) {
            partidaId = id
            estadoSalvo[CHAVE_PARTIDA] = id
        }

        /** Grava o estado atual em segundo plano, depois das gravações anteriores. */
        private fun gravar() {
            val dados = paraGravar()
            viewModelScope.launch {
                gravacoes.withLock {
                    // O id lido aqui já é o da partida nova, se uma acabou de ser iniciada
                    val id = partidaId ?: return@withLock
                    repositorio.salvar(dados.copy(id = id))
                }
            }
        }

        private fun paraGravar(): PartidaSalva {
            val instante = relogio?.let { agora() }
            return PartidaSalva(
                controle = controle,
                girar = girar,
                semente = estado.semente,
                fenInicial = Fen.escrever(estado.inicial),
                lances = estado.lances.map { it.uci },
                resultado = estado.resultado,
                tempoBrancasMs = instante?.let { relogio?.restante(Cor.BRANCA, it) },
                tempoPretasMs = instante?.let { relogio?.restante(Cor.PRETA, it) },
            )
        }

        /** Põe o relógio para correr ou parar conforme a tela e a partida. */
        private fun sincronizarRelogio() {
            val atual = relogio ?: return
            val deveCorrer = carregada && visivel && !estado.acabou
            relogio = if (deveCorrer) atual.iniciar(agora()) else atual.pausar(agora())
            if (deveCorrer && contagem?.isActive != true) {
                contagem = viewModelScope.launch { contar() }
            } else if (!deveCorrer) {
                contagem?.cancel()
            }
        }

        /** Atualiza o tempo na tela e encerra a partida quando o tempo de alguém acaba (FIDE 6.9). */
        private suspend fun contar() {
            while (true) {
                val atual = relogio ?: return
                val restante = atual.restante(atual.vez, agora())
                delay(restante.coerceIn(1L, INTERVALO_DO_RELOGIO_MS))
                val semTempo = relogio?.esgotado(agora())
                if (semTempo != null) {
                    encerrar(Encerramento.TempoEsgotado(semTempo))
                    sincronizarRelogio()
                    gravar()
                }
                publicar()
                if (semTempo != null) return
            }
        }

        private fun publicar() {
            estadoDaTela.value = montarUiState()
        }

        /** Parte do estado de tela que só muda com a partida (não a cada décimo do relógio). */
        private var baseDaTela: Pair<EstadoPartida, PartidaUiState>? = null

        private fun montarUiState(): PartidaUiState {
            // Notação, xeque e empates disponíveis custam geração de lances: só refaz se a partida mudou
            val base =
                baseDaTela?.takeIf { it.first === estado }?.second
                    ?: estado.paraUiState().also { baseDaTela = estado to it }
            val tempo =
                relogio?.let { r ->
                    val instante = agora()
                    TempoNaTela(
                        r.restante(Cor.BRANCA, instante),
                        r.restante(Cor.PRETA, instante),
                        correndo = r.correndo,
                    )
                }
            // Sem girar, as brancas ficam embaixo; girando, quem tem a vez fica embaixo
            val girado = girar && estado.posicao.vez == Cor.PRETA
            return base.copy(tempo = tempo, girado = girado, carregada = carregada)
        }
    }

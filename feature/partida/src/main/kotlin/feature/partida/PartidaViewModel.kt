package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.DesfazerLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ErroPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Relogio
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.TempoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Argumento da rota da partida com o nome do [ControleDeTempo]. O `:app` declara a rota com uma
 * propriedade deste nome, e a navegação a entrega no [SavedStateHandle].
 */
const val ARGUMENTO_CONTROLE_DE_TEMPO = "controleDeTempo"

/** Argumento da rota: girar o tabuleiro para quem joga a cada lance (RF-12). */
const val ARGUMENTO_GIRAR = "girarACadaLance"

private const val CHAVE_LANCES = "lances"
private const val CHAVE_ENCERRAMENTO = "encerramento"
private const val CHAVE_RELOGIO = "relogio"

/** De quanto em quanto tempo o relógio na tela é atualizado (décimos aparecem no fim do tempo). */
private const val INTERVALO_DO_RELOGIO_MS = 100L

/**
 * Partida em fluxo unidirecional (doc 04): recebe [PartidaIntent], chama os casos de uso do
 * domínio e expõe [uiState]. Não tem regra de xadrez: legalidade, fim e empates vêm do domínio.
 *
 * Modo 2 jogadores no mesmo aparelho (passo 25): opcionalmente gira o tabuleiro para quem joga e
 * usa um [Relogio] com o ritmo escolhido. O relógio só corre com a tela visível ([PartidaIntent.Retomar])
 * e a partida em andamento; o tempo vem de [agora], um relógio monotônico trocado nos testes.
 *
 * Os lances (em UCI), o encerramento e o tempo restante ficam no [SavedStateHandle] para a partida
 * sobreviver à rotação e ao processo recriado; a gravação em banco de dados entra no passo 27.
 *
 * Erros esperados (lance ilegal, nada para desfazer) não mudam nada nem mostram mensagem: o
 * jogador nunca é punido por um toque errado (doc 15 §13).
 */
class PartidaViewModel
    @JvmOverloads
    constructor(
        private val estadoSalvo: SavedStateHandle,
        private val agora: () -> Long = SystemClock::elapsedRealtime,
    ) : ViewModel() {
        private val jogarLance = JogarLance()
        private val desfazerLance = DesfazerLance()
        private val encerrarPartida = EncerrarPartida()

        private val controle = ControleDeTempo.doNome(estadoSalvo[ARGUMENTO_CONTROLE_DE_TEMPO])
        private val girar: Boolean = estadoSalvo[ARGUMENTO_GIRAR] ?: false

        private var estado: EstadoPartida = restaurar()
        private var relogio: Relogio? = restaurarRelogio()
        private var visivel = false
        private var contagem: Job? = null
        private val estadoDaTela = MutableStateFlow(montarUiState())

        /** Estado atual da tela. */
        val uiState: StateFlow<PartidaUiState> = estadoDaTela.asStateFlow()

        /** Trata uma ação do jogador. */
        fun processar(intent: PartidaIntent) {
            when (intent) {
                is PartidaIntent.Jogar -> aplicar(jogarLance(estado, intent.lance)) { it.aposLance(agora()) }
                PartidaIntent.Desfazer -> desfazer()
                PartidaIntent.Abandonar -> encerrar(Encerramento.Abandonar(estado.posicao.vez))
                PartidaIntent.CombinarEmpate -> encerrar(Encerramento.EmpateCombinado)
                is PartidaIntent.PedirEmpate -> encerrar(Encerramento.Reivindicar(intent.reivindicacao))
                PartidaIntent.NovaPartida -> novaPartida()
                PartidaIntent.Pausar -> visivel = false
                PartidaIntent.Retomar -> visivel = true
            }
            sincronizarRelogio()
            publicar()
        }

        private fun desfazer() {
            // Desfazer a queda da bandeira traria de volta um relógio zerado, que cairia de novo
            if (estado.resultado is ResultadoPartida.TempoEsgotado) return
            aplicar(desfazerLance(estado)) { it.passarPara(it.vez.oposta, agora()) }
        }

        private fun novaPartida() {
            estadoSalvo.remove<String>(CHAVE_ENCERRAMENTO)
            relogio = if (controle.temRelogio) Relogio.novo(controle) else null
            atualizar(EstadoPartida.doHistorico())
        }

        /** Aplica o [resultado] de um caso de uso e, se deu certo, ajusta o relógio com [noRelogio]. */
        private fun aplicar(
            resultado: Resultado<EstadoPartida, ErroPartida>,
            noRelogio: (Relogio) -> Relogio,
        ) {
            val novo = resultado.valorOuNull() ?: return
            // Jogar ou desfazer reabre a partida: o encerramento salvo deixa de valer
            if (!novo.acabou) estadoSalvo.remove<String>(CHAVE_ENCERRAMENTO)
            relogio = relogio?.let(noRelogio)
            atualizar(novo)
        }

        private fun encerrar(encerramento: Encerramento) {
            val novo = encerrarPartida(estado, encerramento).valorOuNull() ?: return
            estadoSalvo[CHAVE_ENCERRAMENTO] = gravar(encerramento)
            atualizar(novo)
        }

        private fun atualizar(novo: EstadoPartida) {
            estado = novo
            estadoSalvo[CHAVE_LANCES] = ArrayList(novo.lances.map { it.uci })
        }

        /** Põe o relógio para correr ou parar conforme a tela e a partida, e grava o tempo restante. */
        private fun sincronizarRelogio() {
            val atual = relogio ?: return
            val instante = agora()
            val deveCorrer = visivel && !estado.acabou
            relogio = if (deveCorrer) atual.iniciar(instante) else atual.pausar(instante)
            estadoSalvo[CHAVE_RELOGIO] =
                longArrayOf(atual.restante(Cor.BRANCA, instante), atual.restante(Cor.PRETA, instante))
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
                }
                publicar()
                if (semTempo != null) return
            }
        }

        private fun publicar() {
            estadoDaTela.value = montarUiState()
        }

        private fun montarUiState(): PartidaUiState {
            val instante = relogio?.let { agora() }
            val tempo =
                relogio?.let { r ->
                    val t = requireNotNull(instante)
                    TempoNaTela(r.restante(Cor.BRANCA, t), r.restante(Cor.PRETA, t), correndo = r.correndo)
                }
            // Sem girar, as brancas ficam embaixo; girando, quem tem a vez fica embaixo
            val girado = girar && estado.posicao.vez == Cor.PRETA
            return estado.paraUiState(tempo = tempo, girado = girado)
        }

        /** Partida salva (lances em UCI e encerramento), refeita pelos mesmos casos de uso. */
        private fun restaurar(): EstadoPartida {
            val lances = estadoSalvo.get<ArrayList<String>>(CHAVE_LANCES).orEmpty()
            val jogada =
                lances.fold(EstadoPartida.doHistorico()) { atual, uci ->
                    jogarLance(atual, uci).valorOuNull() ?: atual
                }
            val encerramento = estadoSalvo.get<String>(CHAVE_ENCERRAMENTO)?.let(::ler) ?: return jogada
            return encerrarPartida(jogada, encerramento).valorOuNull() ?: jogada
        }

        /** Relógio parado com o tempo salvo, ou cheio numa partida nova; `null` sem relógio. */
        private fun restaurarRelogio(): Relogio? {
            if (!controle.temRelogio) return null
            val salvo = estadoSalvo.get<LongArray>(CHAVE_RELOGIO)
            val novo = Relogio.novo(controle)
            return novo.copy(
                restanteBrancasMs = salvo?.getOrNull(0) ?: novo.restanteBrancasMs,
                restantePretasMs = salvo?.getOrNull(1) ?: novo.restantePretasMs,
                vez = estado.posicao.vez,
            )
        }

        // O encerramento vai para o SavedStateHandle como texto simples ("abandono:BRANCA")
        private fun gravar(encerramento: Encerramento): String =
            when (encerramento) {
                is Encerramento.Abandonar -> "abandono:${encerramento.cor.name}"
                Encerramento.EmpateCombinado -> "acordo"
                is Encerramento.Reivindicar -> "empate:${encerramento.reivindicacao.name}"
                is Encerramento.TempoEsgotado -> "tempo:${encerramento.cor.name}"
            }

        private fun ler(texto: String): Encerramento? {
            val (tipo, valor) = texto.split(':', limit = 2).let { it[0] to it.getOrNull(1) }
            return when (tipo) {
                "abandono" -> valor?.let { Encerramento.Abandonar(Cor.valueOf(it)) }
                "acordo" -> Encerramento.EmpateCombinado
                "empate" -> valor?.let { Encerramento.Reivindicar(Reivindicacao.valueOf(it)) }
                "tempo" -> valor?.let { Encerramento.TempoEsgotado(Cor.valueOf(it)) }
                else -> null
            }
        }
    }

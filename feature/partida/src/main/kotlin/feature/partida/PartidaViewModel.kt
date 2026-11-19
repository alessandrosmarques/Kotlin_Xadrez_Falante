package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.PedirDica
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorDeLances
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.DesfazerLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ErroPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Relogio
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RetomarPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.DicaNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.TempoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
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

/** Argumento da rota: número do nível da IA (passo 33); 0 é a partida de 2 jogadores. */
const val ARGUMENTO_NIVEL_IA = "nivelIa"

/** Argumento da rota: código da [EscolhaDeCor] do jogador contra a IA. */
const val ARGUMENTO_COR_DO_JOGADOR = "corDoJogador"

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
 * Contra a IA (passo 33, RF-10): quando é a vez do computador, o [adversario] pensa numa coroutine
 * e a tela mostra "pensando…" com o tabuleiro travado; a UI nunca espera o motor. Ele só pensa com
 * a tela visível (sair de vista cancela e, ao voltar, pensa de novo). Desfazer tira o par de
 * lances, até voltar à vez do jogador (RF-04). Se o motor falhar, a tela oferece tentar de novo.
 *
 * Avaliação dos lances (passo 34, doc 07 §5): cada lance do jogador (os dois lados com 2 jogadores,
 * só o do jogador contra a IA) entra numa fila e o [analisador] calcula a perda em centipeões (CPL)
 * em segundo plano, num processo só dele, sem atrasar o adversário (ADR-011). A fila só anda com
 * a tela visível; desfazer descarta a análise dos lances desfeitos. O CPL fica em
 * [PartidaUiState.cplPorLance] e alimenta a personalidade no passo 42.
 *
 * Dicas (passo 41, RF-30): o botão "Dica" pede à peça selecionada ou, sem seleção, à mais sábia; a
 * peça tocada também pode oferecer uma sozinha, conforme a confiança. O motor da dica roda no
 * processo da análise ([pedirDica]), e a dica fica na tela até o próximo lance.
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
        private val adversario: AdversarioIa,
        private val balanceamento: Balanceamento,
        private val analisador: AnalisadorDeLances,
        private val pedirDica: PedirDica,
    ) : ViewModel() {
        private val jogarLance = JogarLance()
        private val desfazerLance = DesfazerLance()
        private val encerrarPartida = EncerrarPartida()
        private val retomarPartida = RetomarPartida(jogarLance)

        // TODO(passo-42): XP e confiança do exército salvos; até lá, todos começam do zero
        private val xpDoExercito = XpDoExercito.novo()
        private val confiancaDoExercito = ModeloDeConfianca(balanceamento.personalidade.confianca).exercitoNovo()
        private var pecaSelecionada: Casa? = null
        private var dica: DicaNaTela? = null
        private var buscaDaDica: Job? = null

        private var controle = ControleDeTempo.doCodigo(estadoSalvo[ARGUMENTO_CONTROLE_DE_TEMPO])
        private var girar: Boolean = estadoSalvo[ARGUMENTO_GIRAR] ?: false
        private var partidaId: Long? = estadoSalvo[CHAVE_PARTIDA]
        private val nivelPedido: Int = estadoSalvo[ARGUMENTO_NIVEL_IA] ?: 0
        private val escolhaDeCor = EscolhaDeCor.doCodigo(estadoSalvo[ARGUMENTO_COR_DO_JOGADOR])
        private var modo: ModoDePartida = ModoDePartida.DoisJogadores
        private var pensamento: Job? = null
        private var pensando = false
        private var falhaIa = false
        private val cplPorLance = mutableMapOf<Int, Int>()
        private val filaDeAnalise = ArrayDeque<Int>()
        private var analise: Job? = null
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
                PartidaIntent.Pausar -> {
                    visivel = false
                    pararDePensar()
                    // A análise para fora de vista; a fila continua e anda de novo ao voltar
                    analise?.cancel()
                }

                PartidaIntent.Retomar -> {
                    visivel = true
                }

                else -> {
                    if (carregada) aplicarIntent(intent) else return
                }
            }
            sincronizarRelogio()
            if (mudaAPartida(intent)) gravar()
            publicar()
            talvezPensar()
            analisarFila()
        }

        /** Seleção e dica não mudam a partida: não precisam ser gravadas. */
        private fun mudaAPartida(intent: PartidaIntent): Boolean =
            intent != PartidaIntent.Retomar && intent !is PartidaIntent.SelecionarPeca &&
                intent != PartidaIntent.PedirDica

        override fun onCleared() {
            pararDePensar()
            analise?.cancel()
            // Os processos do motor só ficam abertos enquanto a partida está na tela
            if (modo is ModoDePartida.ContraIa) adversario.liberar()
            analisador.liberar()
        }

        private fun aplicarIntent(intent: PartidaIntent) {
            if (!permitidaContraIa(intent)) return
            prepararMudanca(intent)
            when (intent) {
                is PartidaIntent.Jogar -> jogarDoJogador(intent)

                PartidaIntent.Desfazer -> desfazer()

                is PartidaIntent.Abandonar -> abandonar(intent.cor)

                PartidaIntent.CombinarEmpate -> encerrar(Encerramento.EmpateCombinado)

                is PartidaIntent.PedirEmpate -> encerrar(Encerramento.Reivindicar(intent.reivindicacao))

                PartidaIntent.NovaPartida -> novaPartida()

                PartidaIntent.TentarDeNovo -> falhaIa = false

                is PartidaIntent.SelecionarPeca, PartidaIntent.PedirDica -> tratarDica(intent)

                // Tratados em processar(), antes de a partida carregar
                PartidaIntent.Pausar, PartidaIntent.Retomar -> Unit
            }
        }

        /**
         * Contra a IA, o jogador só age pelo seu lado: na vez do computador o tabuleiro é dele, só o
         * jogador pode desistir, e o computador não negocia empate (só vale o empate pela regra).
         */
        private fun permitidaContraIa(intent: PartidaIntent): Boolean {
            val ia = modo as? ModoDePartida.ContraIa ?: return true
            val vezDaIa = ia.ehVezDaIa(estado)
            return when (intent) {
                is PartidaIntent.Jogar, is PartidaIntent.PedirEmpate, PartidaIntent.PedirDica -> !vezDaIa
                is PartidaIntent.Abandonar -> intent.cor == ia.corDoJogador
                PartidaIntent.CombinarEmpate -> false
                else -> true
            }
        }

        /** Antes de mudar a partida, a dica some e o tabuleiro solta a seleção. */
        private fun prepararMudanca(intent: PartidaIntent) {
            if (!mudaAPartida(intent)) return
            esquecerDica()
            pecaSelecionada = null
        }

        private fun tratarDica(intent: PartidaIntent) {
            if (intent is PartidaIntent.SelecionarPeca) {
                selecionar(
                    intent.casa,
                )
            } else {
                buscarDica(pecaSelecionada, espontanea = false)
            }
        }

        /**
         * A peça tocada (ou `null`, seleção solta). Tocar noutra peça apaga a dica de antes; a peça
         * tocada pode oferecer uma dica sozinha (RF-30), sorteada por peça e por lance.
         */
        private fun selecionar(casa: Casa?) {
            if (casa == pecaSelecionada) return
            pecaSelecionada = casa
            esquecerDica()
            if (casa != null &&
                pedirDica.ofereceSozinha(estado, casa, confiancaDoExercito)
            ) {
                buscarDica(casa, espontanea = true)
            }
        }

        /** Pede a dica da peça na [origem] (ou da mais sábia) em segundo plano. */
        private fun buscarDica(
            origem: Casa?,
            espontanea: Boolean,
        ) {
            buscaDaDica?.cancel()
            val alvo = estado
            buscaDaDica =
                viewModelScope.launch {
                    val nova = pedirDica(alvo, origem, xpDoExercito, confiancaDoExercito).valorOuNull()
                    // A partida mudou enquanto a peça pensava: a dica não vale mais
                    if (estado !== alvo) return@launch
                    dica = nova?.let { it.paraTela(pedirDica.nomeDe(it.quem), alvo.posicao, espontanea) }
                    buscaDaDica = null
                    publicar()
                }
        }

        /** Some com a dica (e cancela a que estava sendo pensada). */
        private fun esquecerDica() {
            buscaDaDica?.cancel()
            buscaDaDica = null
            dica = null
        }

        /** O lance que o jogador fez no tabuleiro entra na fila de análise (passo 34). */
        private fun jogarDoJogador(intent: PartidaIntent.Jogar) {
            val indice = estado.lances.size
            aplicar(jogarLance(estado, intent.lance)) { it.aposLance(agora()) }
            if (estado.lances.size > indice) filaDeAnalise.addLast(indice)
        }

        /**
         * Analisa os lances da fila, um por vez, enquanto a tela está visível. O resultado só vale se o
         * lance ainda está na partida: desfazer cancela a análise e tira da fila os lances desfeitos.
         */
        private fun analisarFila() {
            if (!visivel || analise?.isActive == true || filaDeAnalise.isEmpty()) return
            analise =
                viewModelScope.launch {
                    while (filaDeAnalise.isNotEmpty()) {
                        val indice = filaDeAnalise.first()
                        val alvo = estado
                        if (indice < alvo.lances.size) {
                            val antes = EstadoPartida.doHistorico(alvo.inicial, alvo.lances.take(indice), alvo.semente)
                            // Falha do motor deixa o lance sem CPL: a partida segue (doc 15 §6)
                            analisador.avaliar(antes, alvo.lances[indice]).valorOuNull()?.let {
                                cplPorLance[indice] =
                                    it.cpl
                            }
                        }
                        filaDeAnalise.removeFirst()
                        publicar()
                    }
                }
        }

        /** Cancela a análise em andamento e esquece os lances a partir de [indice] (desfeitos). */
        private fun descartarAnalisesDesde(indice: Int) {
            analise?.cancel()
            analise = null
            cplPorLance.keys.removeAll { it >= indice }
            filaDeAnalise.removeAll { it >= indice }
        }

        private fun abandonar(cor: Cor) {
            pararDePensar()
            encerrar(Encerramento.Abandonar(cor))
        }

        private fun agora(): Long = relogioMonotonico.agora()

        private fun desfazer() {
            // Desfazer a queda da bandeira traria de volta um relógio zerado, que cairia de novo
            if (estado.resultado is ResultadoPartida.TempoEsgotado) return
            pararDePensar()
            falhaIa = false
            desfazerUm()
            // RF-04: contra a IA desfaz o par, até voltar à vez do jogador
            val ia = modo as? ModoDePartida.ContraIa
            if (ia != null && ia.ehVezDaIa(estado) && estado.lances.isNotEmpty()) desfazerUm()
            descartarAnalisesDesde(estado.lances.size)
        }

        private fun desfazerUm() {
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

        /** Começa outra partida com o mesmo ritmo, giro e adversário; a gravada fica no histórico. */
        private fun novaPartida() {
            pararDePensar()
            falhaIa = false
            descartarAnalisesDesde(0)
            prepararNova()
            val dados = paraGravar()
            viewModelScope.launch { gravacoes.withLock { guardarId(repositorio.iniciar(dados)) } }
        }

        private fun prepararNova() {
            estado = EstadoPartida.doHistorico(semente = Random.nextLong())
            modo = modoDaNovaPartida(estado.semente)
            relogio = if (controle.temRelogio) Relogio.novo(controle) else null
        }

        /**
         * O modo da partida que começa: o da rota (a cor aleatória é sorteada de novo a cada partida,
         * com a semente dela), ou, na partida retomada pelo "Continuar", o mesmo adversário de antes.
         */
        private fun modoDaNovaPartida(semente: Long): ModoDePartida =
            if (nivelPedido > 0 && nivelDe(nivelPedido) != null) {
                val corDoJogador = escolhaDeCor.corDoJogador(Random(semente))
                ModoDePartida.ContraIa(nivelPedido, corDoJogador.oposta)
            } else {
                modo
            }

        private fun nivelDe(numero: Int): NivelIa? = balanceamento.niveisIa.find { it.numero == numero }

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
            talvezPensar()
        }

        /** Se é a vez do computador, com a partida na tela e em andamento, ele começa a pensar. */
        private fun talvezPensar() {
            val ia = modo as? ModoDePartida.ContraIa ?: return
            val pode = carregada && visivel && !estado.acabou && !falhaIa && ia.ehVezDaIa(estado)
            val nivel = nivelDe(ia.nivel)
            if (!pode || pensando || nivel == null) return
            val alvo = estado
            pensando = true
            publicar()
            pensamento = viewModelScope.launch { pensar(alvo, nivel) }
        }

        private suspend fun pensar(
            alvo: EstadoPartida,
            nivel: NivelIa,
        ) {
            val resposta = adversario.escolherLance(alvo, nivel)
            pensando = false
            // A partida mudou enquanto ele pensava (desfazer, nova partida): a resposta não vale mais
            if (estado !== alvo) return
            when (resposta) {
                is Resultado.Sucesso -> aplicar(jogarLance(estado, resposta.valor)) { it.aposLance(agora()) }
                is Resultado.Falha -> falhaIa = true
            }
            sincronizarRelogio()
            gravar()
            publicar()
        }

        /** Cancela o pensamento em andamento; o cliente UCI manda `stop` ao motor. */
        private fun pararDePensar() {
            pensamento?.cancel()
            pensamento = null
            pensando = false
        }

        private fun adotar(
            salva: PartidaSalva,
            retomada: EstadoPartida,
        ) {
            controle = salva.controle
            girar = salva.girar
            // Nível que não existe mais no balanceamento (app atualizado): segue como 2 jogadores
            modo =
                salva.modo.takeUnless { it is ModoDePartida.ContraIa && nivelDe(it.nivel) == null }
                    ?: ModoDePartida.DoisJogadores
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
                modo = modo,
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

        /** Se algum lance da partida foi do jogador (os lances alternam a partir de quem começou). */
        private fun jogadorJaJogou(ia: ModoDePartida.ContraIa): Boolean =
            estado.lances.indices.any { i ->
                val quemJogou = if (i % 2 == 0) estado.inicial.vez else estado.inicial.vez.oposta
                quemJogou != ia.corDaIa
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
            val ia = modo as? ModoDePartida.ContraIa
            // Contra a IA, o jogador fica embaixo; sem girar, as brancas; girando, quem tem a vez
            val girado = if (ia != null) ia.corDoJogador == Cor.PRETA else girar && estado.posicao.vez == Cor.PRETA
            return base.copy(
                tempo = tempo,
                girado = girado,
                carregada = carregada,
                corDaIa = ia?.corDaIa,
                nivelIaId = ia?.let { nivelDe(it.nivel)?.id },
                pensando = pensando,
                falhaIa = falhaIa,
                cplPorLance = cplPorLance.toMap(),
                dica = dica,
                buscandoDica = buscaDaDica?.isActive == true,
                // RF-04: só há o que desfazer se o jogador já jogou (o par sai junto)
                podeDesfazer = if (ia == null) base.podeDesfazer else jogadorJaJogou(ia),
            )
        }
    }

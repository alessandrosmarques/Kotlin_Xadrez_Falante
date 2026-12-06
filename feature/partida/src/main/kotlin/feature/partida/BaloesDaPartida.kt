package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.Falas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.MemoriaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.PedidoDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ValorDaVariavel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.BalaoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.FilaDeBaloes
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.Identidades
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.DetectorDeTaticas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Os balões de fala da partida (passo 49): pede a fala ao banco ([Falas]), põe na [FilaDeBaloes]
 * e tira o balão da tela quando o tempo de leitura acaba. Só falam as peças com personalidade.
 *
 * @param comPersonalidade se o exército da cor tem personalidade nesta partida.
 * @param chanceDeComentarOLance a chance de a peça comentar o lance calmo (`falas` no balanceamento).
 * @param aoMudar o balão da tela mudou: a tela precisa ser refeita.
 */
internal class BaloesDaPartida(
    private val falas: Falas,
    private val reprodutor: ReprodutorDeFala,
    private val escopo: CoroutineScope,
    private val comPersonalidade: (Cor) -> Boolean,
    private val chanceDeComentarOLance: Double = 0.0,
    private val aoMudar: () -> Unit,
) {
    /**
     * Os "Balões de fala" das configurações: desligados, nenhum balão aparece. É independente do
     * [audioLigado] (03/12/2026): com o áudio ligado, a peça que tem voz fala mesmo sem balão.
     */
    var ligados: Boolean = true

    /** Quanto as peças falam (configurações, passo 55). */
    var frequencia: FrequenciaDeFalas = FrequenciaDeFalas.NORMAL

    /** O "Áudio das falas" das configurações (ADR-007): desligado, só o balão (se ele estiver ligado). */
    var audioLigado: Boolean = false

    private var fila = FilaDeBaloes()
    private var memoria = MemoriaDeFalas()
    private var tempo: Job? = null
    private var numero = 0L

    /**
     * O balão na tela, ou `null`. Com os balões desligados a fila continua andando (a voz toca e o
     * tempo conta), mas nada aparece na tela.
     */
    val atual: BalaoNaTela?
        get() = if (ligados) fila.atual else null

    /**
     * A peça [quem], na [casa], fala na [situacao]. Quieta se a frequência cala a situação, se não há
     * fala para ela ou se não há como falar: com os balões desligados, só a fala com áudio, e com o
     * áudio ligado (03/12/2026).
     */
    fun falar(
        situacao: SituacaoDaFala,
        quem: IdPersonagem,
        casa: Casa,
        partida: EstadoPartida,
        variaveis: Map<String, ValorDaVariavel> = emptyMap(),
    ) {
        if (!ligados && !audioLigado) return
        val pedido = PedidoDeFala(situacao, quem, partida.semente, partida.lances.size, variaveis)
        val fala = falas.selecionar(pedido, frequencia, memoria) ?: return
        // Sem balão, a fala sem áudio não teria como aparecer: nem entra na fila, para não atrasar a voz
        if (!ligados && !reprodutor.temAudio(fala.id, quem)) return
        memoria = memoria.lembrar(quem, fala.id)
        val antes = fila.atual
        fila =
            fila.oferecer(
                BalaoNaTela(fala.id, fala.texto, casa, fala.situacao, ++numero, fala.textoDoAudio, quem = quem),
            )
        if (fila.atual !== antes) contarTempo()
    }

    /**
     * O que as peças comentam do lance que levou de [antes] a [depois]: quem jogou comenta a
     * promoção, a captura ou o xeque; quem foi capturado se despede; e a peça do outro lado que
     * acabou de ficar atacada e sem defesa avisa (prioridade de alerta).
     */
    fun aoLance(
        antes: EstadoPartida,
        depois: EstadoPartida,
    ) {
        val lance = depois.ultimoLance ?: return
        val quemJogou = antes.posicao.vez
        val identidades = Identidades.aposLances(antes.inicial, antes.lances)
        val casaCapturada = casaCapturadaPor(lance)
        val capturado =
            identidades[casaCapturada]?.takeIf {
                it.cor != quemJogou && antes.posicao[casaCapturada] != null
            }
        val mover = identidades[lance.origem]?.personagem
        if (mover != null && comPersonalidade(quemJogou)) comentarOLance(mover, lance, capturado != null, depois)
        if (capturado != null && comPersonalidade(capturado.cor)) {
            falar(SituacaoDaFala.CAPTURADO, capturado.personagem, casaCapturada, depois)
        }
        avisarAmeaca(antes, depois, quemJogou)
    }

    /**
     * Quem jogou comenta: a promoção, a captura ou o xeque, nessa ordem. O lance calmo, só às vezes
     * ([chanceDeComentarOLance], 02/12/2026): a peça ganha vida sem encher a tela de balões. O sorteio
     * usa a semente e o lance, para desfazer e refazer dizerem o mesmo.
     */
    private fun comentarOLance(
        quem: IdPersonagem,
        lance: Lance,
        capturou: Boolean,
        depois: EstadoPartida,
    ) {
        val situacao =
            when {
                lance.promocao != null -> {
                    SituacaoDaFala.PROMOCAO
                }

                capturou -> {
                    SituacaoDaFala.CAPTURA_FEITA
                }

                depois.emXeque -> {
                    SituacaoDaFala.XEQUE
                }

                Random(depois.semente xor depois.lances.size.toLong()).nextDouble() < chanceDeComentarOLance -> {
                    SituacaoDaFala.LANCE
                }

                else -> {
                    return
                }
            }
        falar(situacao, quem, lance.destino, depois, mapOf("destino" to ValorDaVariavel.NaCasa(lance.destino)))
    }

    /** Onde estava a peça capturada: no en passant, ao lado do destino (FIDE 3.7.3.1). */
    private fun casaCapturadaPor(lance: Lance): Casa =
        if (lance.especial ==
            LanceEspecial.EN_PASSANT
        ) {
            Casa.de(lance.destino.coluna, lance.origem.fileira)
        } else {
            lance.destino
        }

    /** A peça do outro lado que este lance deixou atacada e sem defesa avisa. */
    private fun avisarAmeaca(
        antes: EstadoPartida,
        depois: EstadoPartida,
        quemJogou: Cor,
    ) {
        val ameacado = quemJogou.oposta
        if (!comPersonalidade(ameacado) || depois.acabou) return
        val jaEstavam = DetectorDeTaticas.pecasPenduradas(antes.posicao, quemJogou).map { it.casa }.toSet()
        val novas =
            DetectorDeTaticas.pecasPenduradas(depois.posicao, quemJogou).map { it.casa }.filter {
                it !in
                    jaEstavam
            }
        val casa = novas.firstOrNull() ?: return
        val quem = Identidades.aposLances(depois.inicial, depois.lances)[casa]?.personagem ?: return
        falar(SituacaoDaFala.ALERTA_AMEACA, quem, casa, depois)
    }

    /** O jogador tocou no balão: vem o próximo, se houver. */
    fun fechar() {
        if (fila.atual == null) return
        fila = fila.proximo()
        contarTempo()
        aoMudar()
    }

    /** Desfazer ou nova partida: o que se falava não vale mais. */
    fun limpar() {
        tempo?.cancel()
        reprodutor.parar()
        fila = FilaDeBaloes()
    }

    /**
     * O balão da tela mudou: o áudio da fala nova toca (ou o antigo para) e o tempo de leitura
     * começa a contar.
     */
    private fun contarTempo() {
        tempo?.cancel()
        val novo = fila.atual
        if (novo == null) {
            reprodutor.parar()
            return
        }
        val quem = novo.quem
        val balao = novo.copy(comAudio = audioLigado && quem != null && reprodutor.tocar(novo.id, quem))
        fila = fila.copy(atual = balao)
        tempo =
            escopo.launch {
                delay(balao.duracaoMs)
                fila = fila.proximo()
                // Este job acabou: o próximo balão ganha o seu próprio tempo
                tempo = null
                contarTempo()
                aoMudar()
            }
    }
}

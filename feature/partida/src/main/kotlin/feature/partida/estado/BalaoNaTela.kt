package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa

/** Tempo mínimo de um balão na tela, para qualquer fala ser lida. */
private const val MINIMO_MS = 2_500L

/** Tempo base mais um tanto por caractere: a leitura é proporcional ao texto (passo 49). */
private const val BASE_MS = 1_200L
private const val POR_CARACTERE_MS = 55L

/** Nenhum balão fica mais que isto: a partida não pode ficar parada atrás de uma fala. */
private const val MAXIMO_MS = 7_000L

/**
 * A fala de uma peça num balão (passo 49).
 *
 * @property casa onde a peça que fala está (ou estava, se acabou de ser capturada).
 * @property numero muda a cada balão novo, para a tela saber que é outra fala.
 * @property textoDoAudio o que se grava; com o áudio tocando, é o que o balão mostra (ADR-007).
 * @property comAudio o áudio da fala está tocando (passo 50).
 * @property quem a peça que fala: o áudio é procurado para ela (ADR-007, áudio por peça).
 */
data class BalaoNaTela(
    val id: String,
    val texto: String,
    val casa: Casa,
    val situacao: SituacaoDaFala,
    val numero: Long = 0,
    val textoDoAudio: String = texto,
    val comAudio: Boolean = false,
    val quem: IdPersonagem? = null,
) {
    /** O texto do balão: com o áudio tocando, o mesmo que se ouve. */
    val textoNaTela: String
        get() = if (comAudio) textoDoAudio else texto

    /** A prioridade na fila: a recusa (5) passa na frente de tudo. */
    val prioridade: Int
        get() = situacao.prioridade

    /** Quanto tempo o balão fica, proporcional ao tamanho do texto. */
    val duracaoMs: Long
        get() = (BASE_MS + POR_CARACTERE_MS * textoNaTela.length).coerceIn(MINIMO_MS, MAXIMO_MS)
}

/**
 * A fila de balões (passo 49): **um balão por vez**, nunca dois sobrepostos. Imutável.
 *
 * - Fala mais importante que a da tela interrompe a atual, que é descartada.
 * - Fala igual ou menos importante espera a vez, numa fila de uma só: a fala mais antiga que
 *   esperava perde o lugar para a nova, se a nova for tão importante quanto ela.
 *
 * @property atual o balão na tela, ou `null`.
 * @property espera o próximo, se houver.
 */
data class FilaDeBaloes(
    val atual: BalaoNaTela? = null,
    val espera: BalaoNaTela? = null,
) {
    /** A fila depois de chegar o [balao]. */
    fun oferecer(balao: BalaoNaTela): FilaDeBaloes {
        val naTela = atual
        return when {
            naTela == null -> FilaDeBaloes(atual = balao, espera = espera)
            balao.prioridade > naTela.prioridade -> FilaDeBaloes(atual = balao, espera = espera)
            espera == null || balao.prioridade >= espera.prioridade -> copy(espera = balao)
            else -> this
        }
    }

    /** O balão da tela acabou (o tempo passou ou o jogador tocou nele): vem o que esperava. */
    fun proximo(): FilaDeBaloes = FilaDeBaloes(atual = espera, espera = null)
}

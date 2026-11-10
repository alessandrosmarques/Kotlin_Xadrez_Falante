package io.github.alessandrosmarques.xadrezbruxo.regras.fim

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/** Como a partida acabou sozinha, pelas regras, sem ninguém pedir (FIDE 5 e 9.6). */
sealed interface FimDePartida {
    /** Xeque-mate: [vencedor] ganha (FIDE 5.1.1). */
    data class XequeMate(val vencedor: Cor) : FimDePartida

    /** Afogamento: quem joga não está em xeque e não tem lance legal; empate (FIDE 5.2.1). */
    data object Afogamento : FimDePartida

    /** Material insuficiente: nenhum dos lados consegue dar mate; empate (FIDE 5.2.2, posição morta). */
    data object MaterialInsuficiente : FimDePartida

    /** 75 lances de cada lado sem captura nem lance de peão; empate automático (FIDE 9.6.2). */
    data object SetentaECincoLances : FimDePartida

    /** A mesma posição pela quinta vez; empate automático (FIDE 9.6.1). */
    data object RepeticaoQuintupla : FimDePartida
}

/** Empate que o jogador da vez pode pedir, mas que não acontece sozinho (FIDE 9.2 e 9.3). */
enum class Reivindicacao {
    /** 50 lances de cada lado sem captura nem lance de peão (FIDE 9.3.2). */
    CINQUENTA_LANCES,

    /** A mesma posição pela terceira vez (FIDE 9.2.2). */
    REPETICAO_TRIPLA,
}

/**
 * Situação da partida depois do último lance.
 *
 * @property fim como a partida acabou, ou `null` se continua.
 * @property reivindicacoes empates que quem joga pode pedir agora (vazio se a partida acabou).
 */
data class Situacao(
    val fim: FimDePartida?,
    val reivindicacoes: Set<Reivindicacao>,
) {
    /** Se a partida terminou. */
    val acabou: Boolean
        get() = fim != null
}

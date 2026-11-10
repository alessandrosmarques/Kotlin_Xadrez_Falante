package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LARGURA_0X88

/*
 * Deslocamentos no vetor 0x88 (ADR-009): somar ao índice da casa leva à casa vizinha naquela
 * direção, e `Casa.deslocar` devolve null quando sai do tabuleiro.
 */

/** Uma fileira acima (rumo à 8ª). */
internal const val NORTE = LARGURA_0X88

/** Uma fileira abaixo (rumo à 1ª). */
internal const val SUL = -LARGURA_0X88

/** Uma coluna à direita (rumo à coluna h). */
internal const val LESTE = 1

/** Uma coluna à esquerda (rumo à coluna a). */
internal const val OESTE = -1

/** Torre: as quatro direções retas. */
internal val DIRECOES_RETAS = listOf(NORTE, SUL, LESTE, OESTE)

/** Bispo: as quatro diagonais. */
internal val DIRECOES_DIAGONAIS = listOf(NORTE + LESTE, NORTE + OESTE, SUL + LESTE, SUL + OESTE)

/** Dama e rei: as oito direções. */
internal val DIRECOES_TODAS = DIRECOES_RETAS + DIRECOES_DIAGONAIS

/** Cavalo: os oito saltos em "L" (duas casas numa direção e uma na outra). */
internal val SALTOS_CAVALO =
    listOf(
        2 * NORTE + LESTE,
        2 * NORTE + OESTE,
        2 * SUL + LESTE,
        2 * SUL + OESTE,
        NORTE + 2 * LESTE,
        NORTE + 2 * OESTE,
        SUL + 2 * LESTE,
        SUL + 2 * OESTE,
    )

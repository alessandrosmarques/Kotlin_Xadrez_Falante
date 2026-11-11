package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca

private val FIGURAS =
    mapOf(
        'p' to FiguraPeca.PEAO,
        'n' to FiguraPeca.CAVALO,
        'b' to FiguraPeca.BISPO,
        'r' to FiguraPeca.TORRE,
        'q' to FiguraPeca.DAMA,
        'k' to FiguraPeca.REI,
    )

/** Casa pelo nome ("e4"). */
internal fun casa(nome: String) = CasaTabuleiro("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)

/** Peças do campo de disposição de um FEN (o `:core:ui` não conhece o leitor de FEN das regras). */
internal fun pecasDoFen(disposicao: String): List<PecaNaCasa> =
    disposicao.split('/').flatMapIndexed { i, fileiraTexto ->
        var coluna = 0
        fileiraTexto.mapNotNull { simbolo ->
            val vazias = simbolo.digitToIntOrNull()
            if (vazias != null) {
                coluna += vazias
                null
            } else {
                val lado = if (simbolo.isUpperCase()) LadoPeca.BRANCO else LadoPeca.PRETO
                PecaNaCasa(coluna++, 7 - i, FIGURAS.getValue(simbolo.lowercaseChar()), lado)
            }
        }
    }

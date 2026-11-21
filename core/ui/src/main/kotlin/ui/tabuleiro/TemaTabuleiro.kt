package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.graphics.Color
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo

/**
 * O tema do tabuleiro (passo 56, RF-43): só as cores das casas, da borda e das letras mudam; a
 * geometria, o traço e as peças são os mesmos. O fundo da tela continua de papel.
 */
enum class TemaTabuleiro {
    /** O do wireframe aprovado (doc 13): papel creme e cinza-grafite. */
    PAPEL,

    /** Azul-tinta e lilás, com estrelinhas douradas na borda frontal. */
    NOITE,
}

/** As cores de um tema e se a borda leva estrelas. */
internal data class CoresDoTema(
    val casaClara: Color,
    val casaEscura: Color,
    val borda: Color,
    val letras: Color,
    val estrelas: Boolean,
)

/** As cores deste tema. */
internal fun TemaTabuleiro.cores(): CoresDoTema =
    when (this) {
        TemaTabuleiro.PAPEL -> {
            CoresDoTema(
                casaClara = CoresXadrezBruxo.CasaClara,
                casaEscura = CoresXadrezBruxo.CasaEscura,
                borda = CoresXadrezBruxo.BordaTabuleiro,
                letras = CoresXadrezBruxo.CasaClara,
                estrelas = false,
            )
        }

        TemaTabuleiro.NOITE -> {
            CoresDoTema(
                casaClara = CoresXadrezBruxo.NoiteCasaClara,
                casaEscura = CoresXadrezBruxo.NoiteCasaEscura,
                borda = CoresXadrezBruxo.NoiteBorda,
                letras = CoresXadrezBruxo.NoiteLetras,
                estrelas = true,
            )
        }
    }

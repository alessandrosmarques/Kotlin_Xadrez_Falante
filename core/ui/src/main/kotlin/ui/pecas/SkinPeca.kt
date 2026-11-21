package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

import androidx.compose.ui.graphics.Color
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo

/**
 * O visual da peça (passo 56, RF-41): as mesmas formas e expressões do wireframe, com outra paleta
 * e outros enfeites. Fica no `:core:ui`; o domínio guarda o seu próprio código e a tela converte.
 */
enum class SkinPeca {
    /** A do wireframe aprovado (doc 13): marfim e grafite. */
    CLASSICA,

    /** Lavanda e violeta, estrela dourada no peito e o peão de chapéu de bruxo. */
    BRUXARIA,
}

/** As cores de uma peça: o cel shading do corpo, a pálpebra e a crina do cavalo. */
internal data class PaletaDaPeca(
    val luz: Color,
    val sombra: Color,
    val palpebra: Color,
    val crina: Color,
)

/** A paleta da [skin] para o [lado]. */
internal fun paletaDe(
    skin: SkinPeca,
    lado: LadoPeca,
): PaletaDaPeca =
    when (skin) {
        SkinPeca.CLASSICA -> {
            if (lado == LadoPeca.BRANCO) {
                PaletaDaPeca(
                    CoresXadrezBruxo.PecaBrancaLuz,
                    CoresXadrezBruxo.PecaBrancaSombra,
                    CoresXadrezBruxo.PalpebraBranca,
                    CoresXadrezBruxo.CrinaBranca,
                )
            } else {
                PaletaDaPeca(
                    CoresXadrezBruxo.PecaPretaLuz,
                    CoresXadrezBruxo.PecaPretaSombra,
                    CoresXadrezBruxo.PalpebraPreta,
                    CoresXadrezBruxo.CrinaPreta,
                )
            }
        }

        SkinPeca.BRUXARIA -> {
            if (lado == LadoPeca.BRANCO) {
                PaletaDaPeca(
                    CoresXadrezBruxo.BruxaBrancaLuz,
                    CoresXadrezBruxo.BruxaBrancaSombra,
                    CoresXadrezBruxo.BruxaPalpebraBranca,
                    CoresXadrezBruxo.BruxaCrinaBranca,
                )
            } else {
                PaletaDaPeca(
                    CoresXadrezBruxo.BruxaPretaLuz,
                    CoresXadrezBruxo.BruxaPretaSombra,
                    CoresXadrezBruxo.BruxaPalpebraPreta,
                    CoresXadrezBruxo.BruxaCrinaPreta,
                )
            }
        }
    }

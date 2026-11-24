package io.github.alessandrosmarques.xadrezbruxo.ui.tema

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import org.junit.Test

/**
 * Contraste AA dos textos (passo 57, RNF-14): todo par de cor de texto e fundo usado nas telas
 * tem pelo menos 4,5:1. As checagens do Accessibility Scanner no emulador não medem o contraste
 * do Compose, por isso a conta fica aqui, na paleta.
 */
class ContrasteTest {
    private val fundos = mapOf("Papel" to CoresXadrezBruxo.Papel, "Claro" to CoresXadrezBruxo.Claro)

    private val textos =
        mapOf(
            "Tinta" to CoresXadrezBruxo.Tinta,
            "AzulCaneta" to CoresXadrezBruxo.AzulCaneta,
            "OuroTexto" to CoresXadrezBruxo.OuroTexto,
            "VerdeTexto" to CoresXadrezBruxo.VerdeTexto,
            "VermelhoTexto" to CoresXadrezBruxo.VermelhoTexto,
        )

    private fun contraste(
        a: Color,
        b: Color,
    ): Double {
        val (clara, escura) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (clara + 0.05) / (escura + 0.05)
    }

    @Test
    fun `todo texto colorido deve ter contraste AA sobre o papel e os cartoes`() {
        for ((nomeDoTexto, texto) in textos) {
            for ((nomeDoFundo, fundo) in fundos) {
                withClue(nomeDoTexto, nomeDoFundo) { contraste(texto, fundo) shouldBeGreaterThanOrEqual AA }
            }
        }
    }

    @Test
    fun `texto sobre o botao em destaque deve ter contraste AA`() {
        contraste(CoresXadrezBruxo.Tinta, CoresXadrezBruxo.OuroClaro) shouldBeGreaterThanOrEqual AA
        contraste(CoresXadrezBruxo.Claro, CoresXadrezBruxo.AzulCaneta) shouldBeGreaterThanOrEqual AA
    }

    private fun withClue(
        texto: String,
        fundo: String,
        teste: () -> Unit,
    ) = io.kotest.assertions.withClue("$texto sobre $fundo") { teste() }

    private companion object {
        /** WCAG 2.1, nível AA, texto normal. */
        const val AA = 4.5
    }
}

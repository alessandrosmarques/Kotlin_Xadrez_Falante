package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.GeometriaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import io.github.alessandrosmarques.xadrezbruxo.ui.R as RUi

/**
 * Teste de UI da promoção (passo 23), para cada uma das quatro peças: o peão de b7 vai a b8, o
 * balão abre e o jogador toca na peça. O botão é achado pela descrição acessível, como um leitor
 * de tela faria.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class PromocaoNaTelaTest {
    @get:Rule
    val compose = createComposeRule()

    private val jogados = mutableListOf<Lance>()
    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun abrirTabuleiro() {
        val posicao = requireNotNull(Fen.ler("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1").valorOuNull())
        compose.setContent {
            XadrezBruxoTheme {
                TabuleiroDaPartida(posicao, aoJogar = { jogados += it }, modifier = Modifier.testTag(TAG))
            }
        }
    }

    private fun centro(nome: String): Offset {
        val largura =
            compose
                .onNodeWithTag(TAG)
                .fetchSemanticsNode()
                .size.width
                .toFloat()
        val geometria = GeometriaTabuleiro(largura)
        val canto = geometria.cantoDaCasa("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)
        return canto + Offset(geometria.casa / 2, geometria.casa / 2)
    }

    /** Leva o peão a b8 e escolhe a peça pelo nome no balão. */
    private fun promoverA(nome: Int) {
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("b7")) }
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("b8")) }
        compose.onNodeWithContentDescription(contexto.getString(nome)).assertIsDisplayed().performClick()
    }

    @Test
    fun `deve promover a cada uma das quatro pecas pelo balao`() {
        // Quando: promove uma vez a cada peça (a posição não muda, então dá para repetir)
        promoverA(RUi.string.promocao_dama)
        promoverA(RUi.string.promocao_torre)
        promoverA(RUi.string.promocao_bispo)
        promoverA(RUi.string.promocao_cavalo)

        // Então
        jogados.map { it.uci } shouldBe listOf("b7b8q", "b7b8r", "b7b8b", "b7b8n")
    }

    @Test
    fun `deve fechar o balao sem jogar ao tocar no tabuleiro`() {
        // Dado: o balão aberto
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("b7")) }
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("b8")) }
        compose.onNodeWithContentDescription(contexto.getString(RUi.string.promocao_titulo)).assertIsDisplayed()

        // Quando: toca numa casa vazia
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("e4")) }

        // Então: o balão some e nada é jogado
        compose
            .onAllNodes(
                androidx.compose.ui.test
                    .hasContentDescription(contexto.getString(RUi.string.promocao_titulo)),
            ).fetchSemanticsNodes()
            .shouldBeEmpty()
        jogados.shouldBeEmpty()
    }

    private companion object {
        const val TAG = "tabuleiro"
    }
}

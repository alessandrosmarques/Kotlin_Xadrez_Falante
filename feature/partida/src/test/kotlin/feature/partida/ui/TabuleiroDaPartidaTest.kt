package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaSelecionadaNoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.DestinosNoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.GeometriaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Teste de UI do passo 21: "selecionar, ver destinos, mover", com toque e com arrasto. Roda na
 * JVM com Robolectric. Os destinos são lidos da semântica do tabuleiro, não de pixels.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class TabuleiroDaPartidaTest {
    @get:Rule
    val compose = createComposeRule()

    private val jogados = mutableListOf<Lance>()

    @Before
    fun abrirTabuleiro() {
        compose.setContent {
            XadrezBruxoTheme {
                TabuleiroDaPartida(
                    Posicao.inicial(),
                    aoJogar = { jogados += it },
                    modifier =
                        androidx.compose.ui.Modifier
                            .testTag(TAG),
                )
            }
        }
    }

    /** Centro da casa ("e2") em pixels, relativo ao tabuleiro. */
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

    private fun desenho(): SemanticsNode =
        compose.onNode(SemanticsMatcher.keyIsDefined(DestinosNoTabuleiro)).fetchSemanticsNode()

    private fun casa(nome: String) = CasaTabuleiro("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)

    @Test
    fun `deve selecionar ver os destinos e mover tocando`() {
        // Quando: toca no peão de e2
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("e2")) }

        // Então: e2 fica selecionado e e3/e4 aparecem como destinos
        desenho().config[CasaSelecionadaNoTabuleiro] shouldBe casa("e2")
        desenho().config[DestinosNoTabuleiro] shouldBe setOf(casa("e3"), casa("e4"))

        // Quando: toca em e4
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("e4")) }

        // Então: o lance sai e a seleção some
        jogados.map { it.uci } shouldBe listOf("e2e4")
        desenho().config.getOrNull(CasaSelecionadaNoTabuleiro).shouldBeNull()
    }

    @Test
    fun `deve mover arrastando a peca`() {
        // Quando: arrasta o cavalo de g1 até f3
        compose.onNodeWithTag(TAG).performTouchInput {
            down(centro("g1"))
            moveTo(centro("g2"))
            moveTo(centro("f3"))
            up()
        }

        // Então
        jogados.map { it.uci } shouldBe listOf("g1f3")
    }

    @Test
    fun `nao deve fazer nada no toque invalido`() {
        // Quando: toca numa casa vazia e numa peça das pretas
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("e5")) }
        compose.onNodeWithTag(TAG).performTouchInput { click(centro("e7")) }

        // Então: nada selecionado, nenhum lance
        desenho().config.getOrNull(CasaSelecionadaNoTabuleiro).shouldBeNull()
        desenho().config[DestinosNoTabuleiro].shouldBeEmpty()
        jogados.shouldBeEmpty()
    }

    private companion object {
        const val TAG = "tabuleiro"
    }
}

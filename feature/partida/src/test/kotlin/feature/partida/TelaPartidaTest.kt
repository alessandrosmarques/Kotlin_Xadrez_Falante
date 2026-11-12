package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.GeometriaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Passo 25: uma partida de 2 jogadores até o mate pela tela de verdade, com o tabuleiro girando a
 * cada lance. Cada toque é convertido para pixels pela geometria do lado que está embaixo.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h915dp-xxhdpi")
class TelaPartidaTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val viewModel = PartidaViewModel(SavedStateHandle(mapOf(ARGUMENTO_GIRAR to true))) { 0L }

    @Before
    fun abrirTela() {
        compose.setContent {
            XadrezBruxoTheme {
                TelaPartida(onVoltar = {}, viewModel = viewModel)
            }
        }
    }

    /** Toca na casa [nome] ("e2") olhando o tabuleiro como ele está desenhado agora. */
    private fun tocar(nome: String) {
        val largura =
            compose
                .onNodeWithTag(TAG_TABULEIRO)
                .fetchSemanticsNode()
                .size.width
                .toFloat()
        val geometria = GeometriaTabuleiro(largura, girado = viewModel.uiState.value.girado)
        val canto = geometria.cantoDaCasa("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)
        compose.onNodeWithTag(TAG_TABULEIRO).performTouchInput {
            click(canto + Offset(geometria.casa / 2, geometria.casa / 2))
        }
        compose.waitForIdle()
    }

    private fun jogar(vararg lances: String) {
        for (uci in lances) {
            tocar(uci.substring(0, 2))
            tocar(uci.substring(2, 4))
        }
    }

    @Test
    fun `deve jogar ate o mate alternando a vez e girando o tabuleiro`() {
        // Começa com as brancas embaixo e na vez
        compose.onNodeWithText(contexto.getString(R.string.partida_sua_vez)).assertIsDisplayed()
        viewModel.uiState.value.girado shouldBe false

        // Depois do primeiro lance, as pretas jogam com o tabuleiro virado para elas
        jogar("f2f3")
        viewModel.uiState.value.vez shouldBe Cor.PRETA
        viewModel.uiState.value.girado shouldBe true

        // Mate do louco
        jogar("e7e5", "g2g4", "d8h4")

        // Então: a partida acaba, a faixa anuncia o mate e o tabuleiro não aceita mais lances
        viewModel.uiState.value.resultado shouldBe ResultadoPartida.XequeMate(Cor.PRETA)
        compose
            .onNodeWithText(
                contexto.getString(R.string.partida_fim_mate, contexto.getString(R.string.partida_lado_pretas)),
            ).assertIsDisplayed()
        val posicaoFinal = viewModel.uiState.value.posicao
        jogar("a2a3")
        viewModel.uiState.value.posicao shouldBe posicaoFinal

        // Nova partida volta ao começo
        compose.onNodeWithText(contexto.getString(R.string.partida_nova)).performClick()
        viewModel.uiState.value.posicao shouldBe Posicao.inicial()
    }
}

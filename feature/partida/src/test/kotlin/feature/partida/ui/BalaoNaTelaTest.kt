package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.FalaNoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.TAG_BALAO_DE_FALA
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * O balão de fala sobre a peça (passo 49): aparece sobre o tabuleiro, fecha com um toque e nunca
 * fica junto do balão da promoção. A captura de referência fica em `src/test/screenshots/`.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h420dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BalaoNaTelaTest {
    @get:Rule
    val compose = createComposeRule()

    // O cavalo de g1 recusa
    private val fala = FalaNoTabuleiro(CasaTabuleiro(6, 0), "Bah, mas nem a pau, tchê!")

    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve mostrar a fala sobre o tabuleiro e fechar com um toque`() {
        var fechou = 0
        compose.setContent {
            XadrezBruxoTheme {
                TabuleiroDaPartida(
                    Posicao.inicial(),
                    aoJogar = {},
                    fala = fala,
                    aoFecharFala = { fechou++ },
                )
            }
        }

        compose.onNodeWithTag(TAG_BALAO_DE_FALA).assertTextEquals("Bah, mas nem a pau, tchê!")
        compose.onNodeWithTag(TAG_BALAO_DE_FALA).performClick()

        fechou shouldBe 1
    }

    @Test
    fun `nao deve haver balao sem fala`() {
        compose.setContent { XadrezBruxoTheme { TabuleiroDaPartida(Posicao.inicial(), aoJogar = {}) } }

        compose.onAllNodesWithTag(TAG_BALAO_DE_FALA).fetchSemanticsNodes().size shouldBe 0
    }

    @Test
    fun `captura do balao de fala`() {
        captureRoboImage("src/test/screenshots/balao-de-fala.png", opcoes) {
            XadrezBruxoTheme {
                TabuleiroDaPartida(
                    Posicao.inicial(),
                    aoJogar = {},
                    modifier = Modifier.background(CoresXadrezBruxo.Papel),
                    fala = fala,
                )
            }
        }
    }
}

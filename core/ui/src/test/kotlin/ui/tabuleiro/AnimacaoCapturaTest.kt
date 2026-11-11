package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Animação do lance no meio do caminho (passo 22): com o relógio do Compose parado, avança metade
 * da duração e captura. O cavalo está entre f3 e e5 e o peão capturado cai com cara de susto.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w540dp-h675dp-xhdpi")
class AnimacaoCapturaTest {
    @get:Rule
    val compose = createComposeRule()

    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    // Cxe5 no wireframe da partida: posição depois do lance e o que animar
    private val depois = pecasDoFen("r1bqk1nr/pppp1ppp/2n5/2b1N3/2B1P3/8/PPPP1PPP/RNBQK2R")
    private val cxe5 =
        MovimentoTabuleiro(
            deslocamentos = listOf(Deslocamento(casa("f3"), casa("e5"))),
            capturada = PecaNaCasa(4, 4, FiguraPeca.PEAO, LadoPeca.PRETO),
            numero = 1,
        )

    @Test
    fun `deve mostrar o cavalo no meio do caminho e o peao caindo`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            XadrezBruxoTheme {
                Column(Modifier.fillMaxSize().background(CoresXadrezBruxo.Papel)) {
                    Tabuleiro(depois, movimento = cxe5)
                }
            }
        }

        compose.mainClock.advanceTimeBy(DURACAO_LANCE_MS / 2L)

        compose.onRoot().captureRoboImage("src/test/screenshots/tabuleiro-lance-no-meio.png", roborazziOptions = opcoes)
    }
}

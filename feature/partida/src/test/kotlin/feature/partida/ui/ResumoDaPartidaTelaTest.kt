package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PecaNoResumo
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResumoNaTela
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.SituacaoDoEncerramento
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * O resumo da partida (passo 44): a fala de encerramento, a moral, quem subiu de nível e as peças.
 * A captura de referência fica em `src/test/screenshots/`.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h340dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResumoDaPartidaTelaTest {
    @get:Rule
    val compose = createComposeRule()

    private val rosto = ExpressaoBase("neutro", "sorriso", "baixo", "centro", palpebra = false, suor = false)

    private val resumo =
        ResumoNaTela(
            cor = Cor.BRANCA,
            moralAntes = 60,
            moralDepois = 68,
            pecas =
                listOf(
                    PecaNoResumo("Sir Diagonal", TipoPeca.BISPO, rosto, 60, 70, 46, 1, 2, sobreviveu = true),
                    PecaNoResumo("Dona Ventania", TipoPeca.DAMA, rosto, 60, 73, 81, 1, 1, sobreviveu = true),
                    PecaNoResumo("Cabrito", TipoPeca.PEAO, rosto, 60, 52, 13, 1, 1, sobreviveu = false),
                ),
            quemFala = "Sir Diagonal",
            situacaoDaFala = SituacaoDoEncerramento.SUBIU_NIVEL,
            nivelDaFala = 2,
        )

    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve mostrar a fala, a moral, a subida e cada peca para o leitor de tela`() {
        compose.setContent { XadrezBruxoTheme { ResumoDaPartidaTela(resumo, comCor = false) } }

        compose.onNodeWithText("“Subi para o nível 2! Agora enxergo mais longe.”").assertExists()
        compose.onNodeWithText("— Sir Diagonal").assertExists()
        compose.onNodeWithText("Moral 60% → 68%").assertExists()
        compose.onNodeWithText("★ Sir Diagonal subiu para o nível 2!").assertExists()
        compose
            .onNodeWithContentDescription("Cabrito: confiança de 60 para 52, 13 de XP ganho, capturada")
            .assertExists()
        compose
            .onNodeWithContentDescription("Sir Diagonal: confiança de 60 para 70, 46 de XP ganho, subiu para o nível 2")
            .assertExists()
    }

    @Test
    fun `deve dizer a cor quando ha dois exercitos`() {
        compose.setContent { XadrezBruxoTheme { ResumoDaPartidaTela(resumo, comCor = true) } }

        compose.onNodeWithText("Exército das brancas").assertExists()
    }

    @Test
    fun `captura do resumo da partida`() {
        captureRoboImage("src/test/screenshots/resumo-da-partida.png", opcoes) {
            XadrezBruxoTheme {
                ResumoDaPartidaTela(resumo, comCor = false, Modifier.background(CoresXadrezBruxo.Papel).padding(16.dp))
            }
        }
    }
}

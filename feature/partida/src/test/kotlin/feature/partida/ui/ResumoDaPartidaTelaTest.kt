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
                    PecaNoResumo("Bispo", TipoPeca.BISPO, rosto, 60, 70, 46, 1, 2, sobreviveu = true),
                    PecaNoResumo("Dama", TipoPeca.DAMA, rosto, 60, 73, 81, 1, 1, sobreviveu = true),
                    PecaNoResumo("Peão", TipoPeca.PEAO, rosto, 60, 52, 13, 1, 1, sobreviveu = false),
                ),
            quemFala = "Bispo",
            fala = "Nível 2. Como era de esperar.",
        )

    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve mostrar a fala, a moral, a subida e cada peca para o leitor de tela`() {
        compose.setContent { XadrezBruxoTheme { ResumoDaPartidaTela(resumo, comCor = false) } }

        compose.onNodeWithText("“Nível 2. Como era de esperar.”").assertExists()
        compose.onNodeWithText("— Bispo").assertExists()
        compose.onNodeWithText("Moral 60% → 68%").assertExists()
        compose.onNodeWithText("★ Bispo subiu para o nível 2!").assertExists()
        compose
            .onNodeWithContentDescription("Peão: 60 → 52 +13 XP, capturada")
            .assertExists()
        compose
            .onNodeWithContentDescription("Bispo: 60 → 70 +46 XP, subiu para o nível 2")
            .assertExists()
    }

    @Test
    fun `deve separar pecas do mesmo tipo pela casa de origem`() {
        val torres =
            resumo.copy(
                pecas =
                    listOf("torre-a1", "torre-h1").map {
                        PecaNoResumo("Torre", TipoPeca.TORRE, rosto, 60, 52, 20, 1, 1, sobreviveu = true, codigo = it)
                    },
            )
        compose.setContent { XadrezBruxoTheme { ResumoDaPartidaTela(torres, comCor = false) } }

        compose.onNodeWithContentDescription("Torre (torre-a1): 60 → 52 +20 XP").assertExists()
        compose.onNodeWithContentDescription("Torre (torre-h1): 60 → 52 +20 XP").assertExists()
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

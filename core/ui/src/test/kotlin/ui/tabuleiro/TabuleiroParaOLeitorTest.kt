package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * O tabuleiro para o leitor de tela (passo 57, RNF-14): cada casa diz a coordenada, a peça, o
 * personagem e o estado, e tocar duas vezes nela é o mesmo que tocar na casa.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class TabuleiroParaOLeitorTest {
    @get:Rule
    val compose = createComposeRule()

    private val pecas =
        listOf(
            PecaNaCasa(4, 1, FiguraPeca.PEAO, LadoPeca.BRANCO, nome = "Cabrito"),
            PecaNaCasa(3, 7, FiguraPeca.DAMA, LadoPeca.PRETO),
        )

    @Test
    fun `deve descrever cada casa com a peca, o personagem e o estado`() {
        val destaques = DestaquesTabuleiro(selecionada = casa("e2"), destinos = setOf(casa("e3"), casa("e4")))
        compose.setContent { XadrezBruxoTheme { Tabuleiro(pecas, destaques = destaques) } }

        compose
            .onNodeWithTag(
                tagDaCasa(casa("e2")),
            ).assertContentDescriptionEquals("e2, Cabrito, peão branco, selecionada")
        compose.onNodeWithTag(tagDaCasa(casa("e4"))).assertContentDescriptionEquals("e4, vazia, pode ir para cá")
        compose.onNodeWithTag(tagDaCasa(casa("d8"))).assertContentDescriptionEquals("d8, dama preta")
        compose
            .onNodeWithTag(tagDaCasa(casa("e2")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    @Test
    fun `deve tocar na casa pela acao do leitor de tela`() {
        val tocadas = mutableListOf<CasaTabuleiro>()
        compose.setContent { XadrezBruxoTheme { Tabuleiro(pecas, aoTocar = { tocadas += it }) } }

        compose.onNodeWithTag(tagDaCasa(casa("e2"))).performSemanticsAction(SemanticsActions.OnClick)

        tocadas shouldBe listOf(casa("e2"))
    }
}

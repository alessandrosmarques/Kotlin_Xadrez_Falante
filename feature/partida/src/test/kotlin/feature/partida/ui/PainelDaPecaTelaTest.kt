package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PainelDaPeca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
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
 * O painel da peça (passo 43), como no wireframe da partida: o Cavalo desconfiado, nível 2,
 * com 140 de 300 XP. A captura de referência fica em `src/test/screenshots/`.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h300dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PainelDaPecaTelaTest {
    @get:Rule
    val compose = createComposeRule()

    private val galopante =
        PainelDaPeca(
            nome = "Cavalo",
            codigo = "cavalo-g1",
            sotaque = "Gaúcho",
            tipo = TipoPeca.CAVALO,
            cor = Cor.BRANCA,
            rosto = ExpressaoBase("preocupado", "reto", "baixo", "centro", palpebra = true, suor = false),
            humor = Humor.DESCONFIADO,
            confianca = 28,
            faixa = FaixaDeComportamento.DESCONFIADA,
            nivel = 2,
            niveis = 5,
            xp = 140,
            xpDoNivel = 100,
            xpDoProximo = 300,
        )

    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve dizer tudo numa frase para o leitor de tela`() {
        compose.setContent { XadrezBruxoTheme { PainelDaPecaTela(galopante) } }

        compose
            .onNodeWithTag(TAG_PAINEL_DA_PECA)
            .assertContentDescriptionEquals(
                "Cavalo, cavalo-g1 · sotaque gaúcho. Confiança 28 · desconfiado. Sabedoria nível 2. XP 140 / 300.",
            )
    }

    @Test
    fun `captura do painel da peca`() {
        captureRoboImage("src/test/screenshots/painel-da-peca.png", opcoes) {
            XadrezBruxoTheme {
                PainelDaPecaTela(galopante, Modifier.background(CoresXadrezBruxo.Papel).padding(16.dp))
            }
        }
    }

    /** Passo 57: com a fonte do sistema em 200 %, nada se sobrepõe nem é cortado. */
    @Test
    @Config(qualifiers = "w411dp-h400dp-xxhdpi", fontScale = 2f)
    fun `captura do painel da peca com fonte grande`() {
        captureRoboImage("src/test/screenshots/painel-da-peca-fonte-200.png", opcoes) {
            XadrezBruxoTheme {
                PainelDaPecaTela(galopante, Modifier.background(CoresXadrezBruxo.Papel).padding(16.dp))
            }
        }
    }
}

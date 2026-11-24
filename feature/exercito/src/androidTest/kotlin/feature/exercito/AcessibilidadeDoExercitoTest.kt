package io.github.alessandrosmarques.xadrezbruxo.feature.exercito

import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * As checagens do Accessibility Scanner (Accessibility Test Framework) na tela do exército
 * (passo 57), com uma peça de cada faixa de confiança (as cores das barras e dos números mudam).
 * Rodam só no aparelho: `.\gradlew.bat :feature:exercito:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class AcessibilidadeDoExercitoTest {
    @get:Rule
    val compose = createComposeRule()

    private val rosto = ExpressaoBase("neutro", "sorriso", "baixo", "centro", palpebra = false, suor = false)

    private fun ficha(
        codigo: String,
        tipo: TipoPeca,
        confianca: Int,
        faixa: FaixaDeComportamento,
        humor: Humor,
    ) = FichaNaTela(
        id = requireNotNull(IdPersonagem.doCodigo(codigo)),
        nome = "Galopante",
        nomeDoElenco = "Galopante",
        sotaque = "Gaúcho",
        temperamento = "Orgulhoso e desconfiado",
        tipo = tipo,
        rosto = rosto,
        humor = humor,
        confianca = confianca,
        faixa = faixa,
        nivel = 2,
        niveis = 5,
        xp = 140,
        xpDoProximo = 300,
        skin = SkinDaPeca.BRUXARIA,
    )

    @Test
    fun exercito() {
        val estado =
            ExercitoNaTela(
                moral = 58,
                historico = HistoricoDoExercito(vitorias = 3, empates = 1, derrotas = 2),
                fichas =
                    listOf(
                        ficha("cavalo-g1", TipoPeca.CAVALO, 80, FaixaDeComportamento.LEAL, Humor.CONFIANTE),
                        ficha("dama-d1", TipoPeca.DAMA, 55, FaixaDeComportamento.NEUTRA, Humor.NEUTRO),
                        ficha("peao-e2", TipoPeca.PEAO, 20, FaixaDeComportamento.REBELDE, Humor.BRAVO),
                    ),
            )
        compose.enableAccessibilityChecks()
        compose.setContent { XadrezBruxoTheme { ConteudoDoExercito(estado, { _, _ -> }, {}, {}) } }
        compose.onRoot().tryPerformAccessibilityChecks()
    }
}

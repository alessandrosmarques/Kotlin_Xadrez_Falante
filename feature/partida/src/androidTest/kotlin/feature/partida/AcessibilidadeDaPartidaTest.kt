package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult
import com.google.android.apps.common.testing.accessibility.framework.checks.TouchTargetSizeCheck
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.BalaoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PainelDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PecaNoResumo
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PersonalidadeNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResumoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.hamcrest.Description
import org.hamcrest.TypeSafeMatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * O aviso de alvo de toque das casas do tabuleiro (40 dp num celular de 411 dp) é uma exceção
 * aceita (passo 57): oito casas de 48 dp mais as margens não cabem na largura de um celular, e o
 * tabuleiro também aceita arrastar. As casas são reconhecidas pela descrição ("e4, …").
 */
private object CasaPequena : TypeSafeMatcher<AccessibilityViewCheckResult>() {
    private val coordenada = Regex("^[a-h][1-8], ")

    override fun matchesSafely(resultado: AccessibilityViewCheckResult): Boolean =
        resultado.accessibilityHierarchyCheck == TouchTargetSizeCheck::class.java &&
            coordenada.containsMatchIn(
                resultado.element
                    ?.contentDescription
                    ?.toString()
                    .orEmpty(),
            )

    override fun describeTo(descricao: Description) {
        descricao.appendText("alvo de toque de uma casa do tabuleiro")
    }
}

/**
 * As checagens do Accessibility Scanner (Accessibility Test Framework) na tela da partida
 * (passo 57): no começo, com o painel da peça e um balão, e no fim com o resumo. Rodam só no
 * aparelho: `.\gradlew.bat :feature:partida:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class AcessibilidadeDaPartidaTest {
    @get:Rule
    val compose = createComposeRule()

    private val rosto = ExpressaoBase("preocupado", "reto", "baixo", "centro", palpebra = true, suor = false)

    /** O jogador (brancas) contra o Aprendiz, depois de 1. e4. */
    private val contraIa: PartidaUiState =
        requireNotNull(JogarLance()(EstadoPartida.doHistorico(), "e2e4").valorOuNull())
            .paraUiState()
            .copy(corDaIa = Cor.PRETA, nivelIaId = "aprendiz")

    private val painel =
        PainelDaPeca(
            nome = "Galopante",
            codigo = "cavalo-g1",
            sotaque = "Gaúcho",
            tipo = TipoPeca.CAVALO,
            cor = Cor.BRANCA,
            rosto = rosto,
            humor = Humor.DESCONFIADO,
            confianca = 28,
            faixa = FaixaDeComportamento.DESCONFIADA,
            nivel = 2,
            niveis = 5,
            xp = 140,
            xpDoNivel = 100,
            xpDoProximo = 300,
        )

    private fun checar(tela: @Composable () -> Unit) {
        compose.enableAccessibilityChecks(
            AccessibilityValidator().setRunChecksFromRootView(true).setSuppressingResultMatcher(CasaPequena),
        )
        compose.setContent { XadrezBruxoTheme { tela() } }
        compose.onRoot().tryPerformAccessibilityChecks()
    }

    @Test
    fun inicioDaPartida() = checar { ConteudoDaPartida(contraIa, onIntent = {}, onVoltar = {}) }

    @Test
    fun painelEBalao() {
        val estado =
            contraIa.copy(
                personalidade = PersonalidadeNaTela(moral = 18, painel = painel),
                balao = BalaoNaTela("teste.001", "Eu? Agora? Nem pensar.", Casa.de(6, 0), SituacaoDaFala.RECUSA),
            )
        checar { ConteudoDaPartida(estado, onIntent = {}, onVoltar = {}) }
    }

    @Test
    fun fimComResumo() {
        val estado =
            contraIa.copy(
                resultado = ResultadoPartida.XequeMate(Cor.BRANCA),
                resumo =
                    listOf(
                        ResumoNaTela(
                            cor = Cor.BRANCA,
                            moralAntes = 60,
                            moralDepois = 68,
                            pecas =
                                listOf(
                                    PecaNoResumo("Sir Diagonal", TipoPeca.BISPO, rosto, 60, 70, 46, 1, 2, true),
                                    PecaNoResumo("Cabrito", TipoPeca.PEAO, rosto, 60, 52, 13, 1, 1, false),
                                ),
                            quemFala = "Sir Diagonal",
                            fala = "Nível 2. Como era de esperar.",
                        ),
                    ),
            )
        checar { ConteudoDaPartida(estado, onIntent = {}, onVoltar = {}) }
    }
}

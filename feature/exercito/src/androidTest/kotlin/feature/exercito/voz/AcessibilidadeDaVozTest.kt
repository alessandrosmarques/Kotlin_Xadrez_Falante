package io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz

import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.EstadoDaGravacao
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * As checagens do Accessibility Scanner (ATF) na tela da voz do jogador (ADR-012): uma fala
 * gravada, uma em rascunho e uma sem gravação, com o aviso da permissão negada. Rodam só no
 * aparelho: `.\gradlew.bat :feature:exercito:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class AcessibilidadeDaVozTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun vozDaPeca() {
        val estado =
            VozDaPecaNaTela(
                quem = requireNotNull(IdPersonagem.doCodigo("rei-e1")),
                nome = "Rei",
                grupos =
                    listOf(
                        GrupoDeFalas(
                            SituacaoDaFala.RECUSA,
                            listOf(
                                FalaNaTela(
                                    "arcaico.recusa.001",
                                    "Ir para lá? Seria temeridade! Não irei.",
                                    gravada = true,
                                ),
                                FalaNaTela(
                                    "arcaico.recusa.002",
                                    "Rogo a Vossa Mercê que escolha outra peça.",
                                    gravada = false,
                                ),
                                FalaNaTela("arcaico.recusa.003", "Não me apraz tal destino.", gravada = false),
                            ),
                        ),
                    ),
                emGravacao = "arcaico.recusa.002",
                gravacao = EstadoDaGravacao.Rascunho(2_500),
            )
        compose.enableAccessibilityChecks()
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDaVozDaPeca(
                    estado,
                    AcoesDaVoz(),
                    {},
                    permissaoNegada = true,
                )
            }
        }
        compose.onRoot().tryPerformAccessibilityChecks()
    }
}

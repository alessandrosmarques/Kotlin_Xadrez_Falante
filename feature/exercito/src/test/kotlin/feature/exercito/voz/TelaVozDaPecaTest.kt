package io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz

import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.EstadoDaGravacao
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A tela da voz do jogador (ADR-012): o progresso, os botões de cada momento da gravação e o "Apagar
 * todas" só com confirmação. A captura de referência fica em `src/test/screenshots/`.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TelaVozDaPecaTest {
    @get:Rule
    val compose = createComposeRule()

    private val estado =
        VozDaPecaNaTela(
            quem = requireNotNull(IdPersonagem.doCodigo("rei-e1")),
            nome = "Rei",
            grupos =
                listOf(
                    GrupoDeFalas(
                        SituacaoDaFala.RECUSA,
                        listOf(
                            FalaNaTela("arcaico.recusa.001", "Ir para lá? Seria temeridade! Não irei.", gravada = true),
                            FalaNaTela(
                                "arcaico.recusa.002",
                                "Rogo a Vossa Mercê que escolha outra peça.",
                                gravada = false,
                            ),
                        ),
                    ),
                    GrupoDeFalas(
                        SituacaoDaFala.DICA,
                        listOf(FalaNaTela("arcaico.dica.001", "Atentai: há perigo por ali.", gravada = false)),
                    ),
                ),
        )

    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve mostrar o progresso e as falas por situacao`() {
        compose.setContent { XadrezBruxoTheme { ConteudoDaVozDaPeca(estado, AcoesDaVoz(), {}) } }

        compose.onNodeWithText("Voz de Rei").assertIsDisplayed()
        compose.onNodeWithText("1 de 3 gravadas").assertIsDisplayed()
        compose.onNodeWithText("Quando se recusa a ir").assertIsDisplayed()
        compose.onNodeWithText("Quando dá uma dica").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `cada botao diz a fala ao leitor de tela e chama a acao dela`() {
        val chamadas = mutableListOf<String>()
        val acoes =
            AcoesDaVoz(
                ouvirOriginal = { chamadas += "original:$it" },
                gravar = { chamadas += "gravar:$it" },
                ouvirMinha = { chamadas += "minha:$it" },
                apagar = { chamadas += "apagar:$it" },
            )
        compose.setContent { XadrezBruxoTheme { ConteudoDaVozDaPeca(estado, acoes, {}) } }

        compose
            .onNodeWithContentDescription(
                "Ouvir a original: Atentai: há perigo por ali.",
            ).performScrollTo()
            .performClick()
        compose.onNodeWithContentDescription("Gravar: Atentai: há perigo por ali.").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Ouvir a minha: Ir para lá? Seria temeridade! Não irei.").performClick()
        compose.onNodeWithContentDescription("Apagar: Ir para lá? Seria temeridade! Não irei.").performClick()

        chamadas shouldBe
            listOf(
                "original:arcaico.dica.001",
                "gravar:arcaico.dica.001",
                "minha:arcaico.recusa.001",
                "apagar:arcaico.recusa.001",
            )
    }

    @Test
    fun `gravando mostra o tempo e o parar, e o rascunho oferece ouvir, salvar e regravar`() {
        val chamadas = mutableListOf<String>()
        val acoes =
            AcoesDaVoz(
                parar = { chamadas += "parar" },
                ouvirRascunho = { chamadas += "ouvir" },
                salvar = { chamadas += "salvar" },
                regravar = { chamadas += "regravar" },
                descartar = { chamadas += "cancelar" },
            )
        var tela by mutableStateOf(
            estado.copy(emGravacao = "arcaico.recusa.002", gravacao = EstadoDaGravacao.Gravando(3_200, 8_000)),
        )
        compose.setContent { XadrezBruxoTheme { ConteudoDaVozDaPeca(tela, acoes, {}) } }

        compose.onNodeWithText("Gravando… 3 de 8 segundos").assertIsDisplayed()
        compose.onNodeWithText("Parar").performClick()
        tela = tela.copy(gravacao = EstadoDaGravacao.Rascunho(2_500))
        listOf("Ouvir", "Salvar", "Regravar", "Cancelar").forEach {
            compose.onNodeWithText(it).performScrollTo().performClick()
        }

        chamadas shouldBe listOf("parar", "ouvir", "salvar", "regravar", "cancelar")
    }

    @Test
    fun `apagar todas so depois de confirmar`() {
        var apagou = 0
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDaVozDaPeca(
                    estado,
                    AcoesDaVoz(apagarTodas = { apagou++ }),
                    {},
                )
            }
        }

        compose.onNodeWithTag(TAG_APAGAR_TODAS).performScrollTo().performClick()
        compose.onNodeWithText("Manter as gravações").performClick()
        apagou shouldBe 0
        compose.onNodeWithTag(TAG_APAGAR_TODAS).performScrollTo().performClick()
        compose.onNodeWithText("Apagar todas").performClick()

        apagou shouldBe 1
    }

    @Test
    fun `sem permissao, explica e oferece abrir os ajustes`() {
        var abriu = 0
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDaVozDaPeca(estado, AcoesDaVoz(), {}, permissaoNegada = true, aoAbrirAjustes = { abriu++ })
            }
        }

        compose.onNodeWithText("Abrir os ajustes do app").performClick()

        abriu shouldBe 1
    }

    @Test
    fun `captura da tela da voz`() {
        captureRoboImage("src/test/screenshots/tela-da-voz.png", opcoes) {
            XadrezBruxoTheme {
                ConteudoDaVozDaPeca(
                    estado.copy(emGravacao = "arcaico.recusa.002", gravacao = EstadoDaGravacao.Rascunho(2_500)),
                    AcoesDaVoz(),
                    {},
                    Modifier.background(CoresXadrezBruxo.Papel),
                )
            }
        }
    }

    @Test
    fun `toda situacao de fala tem titulo na lista`() {
        TITULOS.keys shouldBe SituacaoDaFala.entries.toSet()
    }
}

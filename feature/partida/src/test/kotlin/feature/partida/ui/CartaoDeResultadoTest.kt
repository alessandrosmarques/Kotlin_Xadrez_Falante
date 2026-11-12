package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Passo 26, "cada tipo de resultado mostra a tela certa": percorre todos os fins possíveis (mate
 * de cada lado, desistência, tempo e os oito motivos de empate) e confere título, motivo e placar.
 * As capturas de referência ficam em `src/test/screenshots/`.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CartaoDeResultadoTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    private fun texto(
        id: Int,
        vararg args: Any,
    ) = contexto.getString(id, *args)

    private val asBrancas get() = texto(R.string.partida_lado_brancas)
    private val asPretas get() = texto(R.string.partida_lado_pretas)

    /** Cada resultado com o título, o motivo e o placar esperados. */
    private fun esperados(): List<Triple<ResultadoPartida, Pair<String, String>, String>> {
        val mate = texto(R.string.resultado_titulo_mate)
        val empate = texto(R.string.resultado_titulo_empate)
        val motivos =
            mapOf(
                MotivoEmpate.AFOGAMENTO to R.string.resultado_empate_afogamento,
                MotivoEmpate.MATERIAL_INSUFICIENTE to R.string.resultado_empate_material,
                MotivoEmpate.SETENTA_E_CINCO_LANCES to R.string.resultado_empate_75_lances,
                MotivoEmpate.REPETICAO_QUINTUPLA to R.string.resultado_empate_quintupla,
                MotivoEmpate.CINQUENTA_LANCES to R.string.resultado_empate_50_lances,
                MotivoEmpate.REPETICAO_TRIPLA to R.string.resultado_empate_tripla,
                MotivoEmpate.ACORDO to R.string.resultado_empate_acordo,
                MotivoEmpate.TEMPO_SEM_MATERIAL to R.string.resultado_empate_tempo,
            )
        // Todo motivo de empate precisa estar aqui: um motivo novo sem texto quebra o teste
        motivos.keys shouldBe MotivoEmpate.entries.toSet()
        val brancas = texto(R.string.resultado_cor_brancas)
        val pretas = texto(R.string.resultado_cor_pretas)
        return listOf(
            Triple(ResultadoPartida.XequeMate(Cor.BRANCA), mate to texto(R.string.resultado_vitoria, asBrancas), "1-0"),
            Triple(ResultadoPartida.XequeMate(Cor.PRETA), mate to texto(R.string.resultado_vitoria, asPretas), "0-1"),
            Triple(
                ResultadoPartida.Abandono(Cor.BRANCA),
                texto(R.string.resultado_titulo_abandono) to
                    texto(R.string.resultado_detalhe_abandono, brancas, asPretas),
                "0-1",
            ),
            Triple(
                ResultadoPartida.TempoEsgotado(Cor.PRETA),
                texto(R.string.resultado_titulo_tempo) to texto(R.string.resultado_detalhe_tempo, pretas, asBrancas),
                "1-0",
            ),
        ) + motivos.map { (motivo, id) -> Triple(ResultadoPartida.Empate(motivo), empate to texto(id), "1/2-1/2") }
    }

    @Test
    fun `deve mostrar o titulo o motivo e o placar de cada tipo de resultado`() {
        // Dado: um cartão cujo resultado o teste troca
        val casos = esperados()
        var atual by mutableStateOf(casos.first().first)
        compose.setContent {
            XadrezBruxoTheme {
                CartaoDeResultado(atual, lances = 23, aoNovaPartida = {}, aoVerTabuleiro = {}, aoMenu = {})
            }
        }

        for ((resultado, textos, placar) in casos) {
            // Quando
            atual = resultado
            compose.waitForIdle()

            // Então
            compose.onNodeWithText(textos.first).assertIsDisplayed()
            compose.onNodeWithText(textos.second).assertIsDisplayed()
            compose.onNodeWithText(texto(R.string.resultado_placar, placar, "23 lances")).assertIsDisplayed()
        }
    }

    @Test
    fun `deve chamar cada acao do cartao`() {
        val chamadas = mutableListOf<String>()
        compose.setContent {
            XadrezBruxoTheme {
                CartaoDeResultado(
                    ResultadoPartida.XequeMate(Cor.PRETA),
                    lances = 1,
                    aoNovaPartida = { chamadas += "nova" },
                    aoVerTabuleiro = { chamadas += "tabuleiro" },
                    aoMenu = { chamadas += "menu" },
                )
            }
        }

        compose.onNodeWithText(texto(R.string.resultado_placar, "0-1", "1 lance")).assertIsDisplayed()
        compose.onNodeWithText(texto(R.string.partida_nova)).performClick()
        compose.onNodeWithText(texto(R.string.resultado_ver_tabuleiro)).performClick()
        compose.onNodeWithText(texto(R.string.partida_voltar)).performClick()

        chamadas shouldBe listOf("nova", "tabuleiro", "menu")
    }

    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    private fun capturar(
        arquivo: String,
        resultado: ResultadoPartida,
    ) {
        captureRoboImage("src/test/screenshots/$arquivo", opcoes) {
            XadrezBruxoTheme {
                CartaoDeResultado(
                    resultado,
                    lances = 23,
                    aoNovaPartida = {},
                    aoVerTabuleiro = {},
                    aoMenu = {},
                    modifier = Modifier.background(CoresXadrezBruxo.Papel).padding(16.dp),
                )
            }
        }
    }

    @Test
    @Config(qualifiers = "w411dp-h560dp-xxhdpi")
    fun `captura do cartao de vitoria`() {
        capturar("resultado-mate.png", ResultadoPartida.XequeMate(Cor.PRETA))
    }

    @Test
    @Config(qualifiers = "w411dp-h560dp-xxhdpi")
    fun `captura do cartao de empate`() {
        capturar("resultado-empate.png", ResultadoPartida.Empate(MotivoEmpate.AFOGAMENTO))
    }
}

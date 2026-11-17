package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Modelo de teste de tela Compose (passo 8), com as escolhas da partida de 2 jogadores
 * (passo 25) e contra a IA (passo 33). Roda na JVM com Robolectric, sem emulador,
 * por isso entra no CI. O executor é JUnit 4 (exigência do Robolectric).
 */
@RunWith(AndroidJUnit4::class)
class TelaMenuTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val niveis = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).niveisIa
    private var escolha: EscolhaDaPartida? = null

    private fun abrirMenu(podeContinuar: Boolean = false) {
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDoMenu(
                    podeContinuar = podeContinuar,
                    niveisIa = niveis,
                    onNovaPartida = { escolha = it },
                    onContinuar = {},
                    onHistorico = {},
                )
            }
        }
    }

    private fun tocar(texto: String) {
        compose.onNodeWithText(texto).performScrollTo().performClick()
    }

    @Test
    fun `deve mostrar o titulo e chamar nova partida ao tocar no botao`() {
        // Dado
        abrirMenu()
        compose.onNodeWithText(contexto.getString(R.string.menu_titulo)).assertIsDisplayed()

        // Quando
        tocar(contexto.getString(R.string.menu_nova_partida))

        // Então: 2 jogadores, sem relógio e sem girar por padrão (RF-06, RF-12)
        escolha shouldBe EscolhaDaPartida(ControleDeTempo.SEM_RELOGIO, girar = false)
    }

    @Test
    fun `deve levar o relogio e o giro escolhidos para a partida`() {
        abrirMenu()

        tocar(contexto.getString(R.string.menu_relogio_ritmo, 10, 5))
        tocar(contexto.getString(R.string.menu_girar))
        tocar(contexto.getString(R.string.menu_nova_partida))

        escolha shouldBe EscolhaDaPartida(ControleDeTempo.DEZ_MAIS_CINCO, girar = true)
    }

    @Test
    fun `deve levar o nivel e a cor escolhidos contra a IA`() {
        // Dado
        abrirMenu()

        // Quando: contra a IA, o Mago, jogando de pretas, com relógio
        tocar(contexto.getString(R.string.menu_contra_ia))
        tocar("Mago")
        tocar(contexto.getString(R.string.menu_cor_pretas))
        tocar(contexto.getString(R.string.menu_relogio_ritmo, 5, 3))
        tocar(contexto.getString(R.string.menu_nova_partida))

        // Então
        escolha shouldBe
            EscolhaDaPartida(ControleDeTempo.CINCO_MAIS_TRES, girar = false, nivelIa = 5, cor = EscolhaDeCor.PRETAS)
    }

    @Test
    fun `deve esconder o giro do tabuleiro contra a IA`() {
        abrirMenu()

        tocar(contexto.getString(R.string.menu_contra_ia))

        compose.onNodeWithText(contexto.getString(R.string.menu_girar)).assertDoesNotExist()
        compose.onNodeWithText("Arquimago").assertExists()
    }

    @Test
    fun `deve mostrar continuar so quando ha partida em andamento`() {
        var continuou = 0
        var podeContinuar by mutableStateOf(false)
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDoMenu(
                    podeContinuar,
                    niveis,
                    onNovaPartida = {},
                    onContinuar = { continuou++ },
                    onHistorico = {},
                )
            }
        }
        compose.onNodeWithText(contexto.getString(R.string.menu_continuar)).assertDoesNotExist()

        podeContinuar = true
        compose.onNodeWithText(contexto.getString(R.string.menu_continuar)).performClick()

        continuou shouldBe 1
    }
}

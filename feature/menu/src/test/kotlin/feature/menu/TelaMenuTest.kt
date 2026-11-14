package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Modelo de teste de tela Compose (passo 8), com as escolhas da partida de 2 jogadores
 * (passo 25). Roda na JVM com Robolectric, sem emulador,
 * por isso entra no CI. O executor é JUnit 4 (exigência do Robolectric).
 */
@RunWith(AndroidJUnit4::class)
class TelaMenuTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `deve mostrar o titulo e chamar nova partida ao tocar no botao`() {
        // Dado
        var escolha: Pair<ControleDeTempo, Boolean>? = null
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDoMenu(podeContinuar = false, onNovaPartida = {
                    controle,
                    girar,
                    ->
                    escolha = controle to girar
                }, onContinuar = {}, onHistorico = {})
            }
        }
        compose.onNodeWithText(contexto.getString(R.string.menu_titulo)).assertIsDisplayed()

        // Quando
        compose.onNodeWithText(contexto.getString(R.string.menu_nova_partida)).performClick()

        // Então: sem relógio e sem girar por padrão (RF-06, RF-12)
        escolha shouldBe (ControleDeTempo.SEM_RELOGIO to false)
    }

    @Test
    fun `deve levar o relogio e o giro escolhidos para a partida`() {
        var escolha: Pair<ControleDeTempo, Boolean>? = null
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDoMenu(podeContinuar = false, onNovaPartida = {
                    controle,
                    girar,
                    ->
                    escolha = controle to girar
                }, onContinuar = {}, onHistorico = {})
            }
        }

        compose.onNodeWithText(contexto.getString(R.string.menu_relogio_ritmo, 10, 5)).performClick()
        compose.onNodeWithText(contexto.getString(R.string.menu_girar)).performClick()
        compose.onNodeWithText(contexto.getString(R.string.menu_nova_partida)).performClick()

        escolha shouldBe (ControleDeTempo.DEZ_MAIS_CINCO to true)
    }

    @Test
    fun `deve mostrar continuar so quando ha partida em andamento`() {
        var continuou = 0
        var podeContinuar by mutableStateOf(false)
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDoMenu(podeContinuar, onNovaPartida = {
                    _,
                    _,
                    ->
                }, onContinuar = { continuou++ }, onHistorico = {})
            }
        }
        compose.onNodeWithText(contexto.getString(R.string.menu_continuar)).assertDoesNotExist()

        podeContinuar = true
        compose.onNodeWithText(contexto.getString(R.string.menu_continuar)).performClick()

        continuou shouldBe 1
    }
}

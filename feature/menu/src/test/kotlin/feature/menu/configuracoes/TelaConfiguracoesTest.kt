package io.github.alessandrosmarques.xadrezbruxo.feature.menu.configuracoes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** As configurações e os créditos (passo 55): cada controle muda a configuração certa. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class TelaConfiguracoesTest {
    @get:Rule
    val compose = createComposeRule()

    private var configuracoes by mutableStateOf(Configuracoes())

    private fun abrir() {
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDasConfiguracoes(configuracoes, aoMudar = { configuracoes = it(configuracoes) }, onVoltar = {})
            }
        }
    }

    @Test
    fun `deve mudar a frequencia e o audio das falas`() {
        abrir()

        compose.onNodeWithText("Pouco").performClick()
        compose.onNodeWithText("Só recusas, alertas e táticas.").assertIsDisplayed()
        compose.onNodeWithText("Áudio das falas").performClick()

        configuracoes.frequenciaDeFalas shouldBe FrequenciaDeFalas.POUCA
        configuracoes.audioDasFalas shouldBe true
    }

    @Test
    fun `deve ligar e desligar as opcoes do jogo`() {
        abrir()

        compose.onNodeWithText("Peças podem recusar").assertIsOn().performClick()
        compose.onNodeWithText("Girar o tabuleiro a cada lance").assertIsOff().performClick()
        compose.onNodeWithText("Reduzir animações").performScrollTo().performClick()

        configuracoes shouldBe Configuracoes(recusasLigadas = false, girarTabuleiro = true, reduzirAnimacoes = true)
    }

    @Test
    fun `deve trocar o tema do tabuleiro`() {
        abrir()

        compose.onNodeWithText("Noite").performScrollTo().performClick()

        configuracoes.temaDoTabuleiro shouldBe TemaDoTabuleiro.NOITE
    }

    @Test
    fun `deve mostrar os creditos e as licencas`() {
        abrir()

        listOf(
            "Stockfish 15.1",
            "GNU GPL versão 3",
            "SIL Open Font License",
            "Arte das peças",
            "github.com/alessandrosmarques/xadrezbruxo",
        ).forEach {
            compose.onNodeWithText(it, substring = true).performScrollTo().assertIsDisplayed()
        }
    }
}

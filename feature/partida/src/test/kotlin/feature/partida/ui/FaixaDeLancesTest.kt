package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A faixa de lances para o leitor de tela (passo 57): vazia, ela diz que ainda não há lance. */
@RunWith(AndroidJUnit4::class)
class FaixaDeLancesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `vazia deve dizer que ainda nao ha lance`() {
        compose.setContent { XadrezBruxoTheme { FaixaDeLances(emptyList()) } }

        compose.onNodeWithTag(TAG_LANCES).assertContentDescriptionEquals("Nenhum lance ainda")
    }

    @Test
    fun `com lances deve mostrar o texto deles`() {
        compose.setContent { XadrezBruxoTheme { FaixaDeLances(listOf("e4", "e5", "Cf3")) } }

        compose.onNodeWithText("1. e4 e5 2. Cf3").assertExists()
    }
}

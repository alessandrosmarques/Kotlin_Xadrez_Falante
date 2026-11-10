package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Modelo de teste de tela Compose (passo 8). Roda na JVM com Robolectric, sem emulador,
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
        var toques = 0
        compose.setContent {
            XadrezBruxoTheme {
                TelaMenu(onNovaPartida = { toques++ })
            }
        }
        compose.onNodeWithText(contexto.getString(R.string.menu_titulo)).assertIsDisplayed()

        // Quando
        compose.onNodeWithText(contexto.getString(R.string.menu_nova_partida)).performClick()

        // Então
        toques shouldBe 1
    }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.Perfil
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A escolha do perfil no menu (passo 53): o nome de quem joga, trocar e criar até 4. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EscolhaDoPerfilTest {
    @get:Rule
    val compose = createComposeRule()

    private val dois = PerfisNoMenu(listOf(Perfil(1L, ""), Perfil(2L, "Ana")), ativo = 1L)

    @Test
    fun `deve mostrar quem joga e trocar de perfil`() {
        var escolhido = 0L
        compose.setContent {
            XadrezBruxoTheme {
                EscolhaDoPerfil(dois, aoEscolher = {}, aoCriar = {})
                ConteudoDosPerfis(dois, aoEscolher = { escolhido = it }, aoCriar = {}, aoFechar = {})
            }
        }

        compose.onNodeWithText("Jogando: Jogador 1").assertIsDisplayed()
        compose.onNodeWithText("Quem vai jogar?").assertIsDisplayed()
        compose.onNodeWithText("Ana").performClick()

        escolhido shouldBe 2L
    }

    @Test
    fun `deve criar um perfil com o nome digitado`() {
        var criado = ""
        // Fora do Dialog: com o campo de texto dentro dele, o Compose não fica ocioso no Robolectric
        compose.setContent {
            XadrezBruxoTheme { ConteudoDosPerfis(dois, aoEscolher = {}, aoCriar = { criado = it }, aoFechar = {}) }
        }

        compose.onNodeWithTag(TAG_NOME_DO_PERFIL).performTextInput("Bia")
        compose.onNodeWithText("Criar perfil").performClick()

        criado shouldBe "Bia"
    }

    @Test
    fun `nao deve oferecer perfil novo com 4 perfis`() {
        val quatro = PerfisNoMenu((1L..4L).map { Perfil(it, "P$it") }, ativo = 4L)
        compose.setContent { XadrezBruxoTheme { EscolhaDoPerfil(quatro, aoEscolher = {}, aoCriar = {}) } }

        compose.onNodeWithText("Jogando: P4").performClick()

        compose.onNodeWithText("O aparelho já tem 4 perfis, o máximo.").assertIsDisplayed()
        compose.onNodeWithTag(TAG_NOME_DO_PERFIL).assertDoesNotExist()
    }
}

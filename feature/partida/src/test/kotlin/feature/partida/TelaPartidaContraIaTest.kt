package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tela da partida contra a IA (passo 33), sem ViewModel: o painel do computador com o nível e
 * "pensando…", o aviso de falha com "Tentar de novo" e a desistência só do jogador.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h915dp-xxhdpi")
class TelaPartidaContraIaTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val intencoes = mutableListOf<PartidaIntent>()

    /** O jogador (brancas) jogou e4; é a vez do computador (pretas, Mago). */
    private fun vezDaIa(
        pensando: Boolean = true,
        falhaIa: Boolean = false,
    ): PartidaUiState =
        requireNotNull(JogarLance()(EstadoPartida.doHistorico(), "e2e4").valorOuNull())
            .paraUiState()
            .copy(corDaIa = Cor.PRETA, nivelIaId = "mago", pensando = pensando, falhaIa = falhaIa)

    private fun abrir(estado: PartidaUiState) {
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDaPartida(estado, onIntent = { intencoes += it }, onVoltar = {})
            }
        }
    }

    @Test
    fun `deve mostrar o nivel e pensando no painel do computador`() {
        abrir(vezDaIa())

        compose.onNodeWithText("Pretas · Mago").assertExists()
        compose.onNodeWithText(contexto.getString(R.string.partida_pensando)).assertExists()
    }

    @Test
    fun `deve travar o tabuleiro na vez do computador`() {
        vezDaIa().tabuleiroLiberado shouldBe false
        vezDaIa().copy(corDaIa = Cor.BRANCA).tabuleiroLiberado shouldBe true
    }

    @Test
    fun `deve pedir de novo o lance quando o motor falha`() {
        // Dado
        abrir(vezDaIa(pensando = false, falhaIa = true))
        compose.onNodeWithText(contexto.getString(R.string.partida_ia_falhou)).assertExists()

        // Quando
        compose.onNodeWithTag(TAG_FALHA_IA).assertExists()
        compose.onNodeWithText(contexto.getString(R.string.partida_tentar_de_novo)).performClick()

        // Então
        intencoes shouldContainExactly listOf(PartidaIntent.TentarDeNovo)
    }

    @Test
    fun `deve deixar so o jogador desistir`() {
        // Dado
        abrir(vezDaIa(pensando = false))

        // Quando
        compose.onNodeWithText(contexto.getString(R.string.partida_desistir)).performClick()
        compose.onNodeWithText(contexto.getString(R.string.desistir_brancas)).assertDoesNotExist()
        compose.onNodeWithText(contexto.getString(R.string.desistir_contra_ia)).performClick()

        // Então: desiste o lado do jogador (brancas)
        intencoes shouldContainExactly listOf(PartidaIntent.Abandonar(Cor.BRANCA))
    }

    @Test
    fun `nao deve oferecer empate combinado ao computador`() {
        abrir(vezDaIa(pensando = false))

        compose.onNodeWithText(contexto.getString(R.string.partida_empate)).performClick()

        compose.onNodeWithText(contexto.getString(R.string.empate_aceitar)).assertDoesNotExist()
        compose.onNodeWithText(contexto.getString(R.string.empate_contra_ia_ainda_nao)).assertExists()
    }
}

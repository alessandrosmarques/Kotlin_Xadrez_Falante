package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.pedirDicaDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorSomenteTexto
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.TAG_CARTAO_RESULTADO
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.GeometriaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Passos 25 e 26: uma partida de 2 jogadores até o mate pela tela de verdade, com o tabuleiro
 * girando a cada lance, e os fins por desistência e empate pelos diálogos. Cada toque é
 * convertido para pixels pela geometria do lado que está embaixo.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h915dp-xxhdpi")
class TelaPartidaTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val viewModel =
        PartidaViewModel(
            SavedStateHandle(mapOf(ARGUMENTO_GIRAR to true)),
            RepositorioEmMemoria(),
            RelogioMonotonico { 0L },
            AdversarioFalso(),
            requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()),
            AnalisadorFalso(),
            pedirDicaDeTeste(),
            requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
            FalasDeTeste(),
            ReprodutorSomenteTexto,
            ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)),
            ExercitoEmMemoria(),
        )

    @Before
    fun abrirTela() {
        compose.setContent {
            XadrezBruxoTheme {
                TelaPartida(onVoltar = {}, viewModel = viewModel)
            }
        }
    }

    /** Toca na casa [nome] ("e2") olhando o tabuleiro como ele está desenhado agora. */
    private fun tocar(nome: String) {
        val largura =
            compose
                .onNodeWithTag(TAG_TABULEIRO)
                .fetchSemanticsNode()
                .size.width
                .toFloat()
        val geometria = GeometriaTabuleiro(largura, girado = viewModel.uiState.value.girado)
        val canto = geometria.cantoDaCasa("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)
        compose.onNodeWithTag(TAG_TABULEIRO).performTouchInput {
            click(canto + Offset(geometria.casa / 2, geometria.casa / 2))
        }
        compose.waitForIdle()
    }

    private fun texto(
        id: Int,
        vararg args: Any,
    ) = contexto.getString(id, *args)

    private fun jogar(vararg lances: String) {
        for (uci in lances) {
            tocar(uci.substring(0, 2))
            tocar(uci.substring(2, 4))
        }
    }

    @Test
    fun `deve jogar ate o mate alternando a vez e girando o tabuleiro`() {
        // Começa com as brancas embaixo e na vez
        compose.onNodeWithText(texto(R.string.partida_sua_vez)).assertIsDisplayed()
        viewModel.uiState.value.girado shouldBe false

        // Depois do primeiro lance, as pretas jogam com o tabuleiro virado para elas
        jogar("f2f3")
        viewModel.uiState.value.vez shouldBe Cor.PRETA
        viewModel.uiState.value.girado shouldBe true

        // Mate do louco
        jogar("e7e5", "g2g4", "d8h4")

        // Então: a partida acaba e o cartão de resultado aparece
        viewModel.uiState.value.resultado shouldBe ResultadoPartida.XequeMate(Cor.PRETA)
        compose.onNodeWithText(texto(R.string.resultado_titulo_mate)).assertIsDisplayed()
        compose
            .onNodeWithText(
                texto(R.string.resultado_vitoria, texto(R.string.partida_lado_pretas)),
            ).assertIsDisplayed()

        // "Ver tabuleiro" fecha o cartão; a faixa fica e o tabuleiro não aceita mais lances
        compose.onNodeWithText(texto(R.string.resultado_ver_tabuleiro)).performClick()
        compose.onNodeWithTag(TAG_CARTAO_RESULTADO).assertDoesNotExist()
        compose
            .onNodeWithText(
                texto(R.string.partida_fim_mate, texto(R.string.partida_lado_pretas)),
            ).assertIsDisplayed()
        val posicaoFinal = viewModel.uiState.value.posicao
        jogar("a2a3")
        viewModel.uiState.value.posicao shouldBe posicaoFinal

        // O botão Resultado reabre o cartão, e Nova partida volta ao começo
        compose.onNodeWithText(texto(R.string.partida_ver_resultado)).performClick()
        compose.onNodeWithTag(TAG_CARTAO_RESULTADO).assertIsDisplayed()
        compose
            .onNode(hasText(texto(R.string.partida_nova)) and hasAnyAncestor(hasTestTag(TAG_CARTAO_RESULTADO)))
            .performClick()
        viewModel.uiState.value.posicao shouldBe Posicao.inicial()
        compose.onNodeWithTag(TAG_CARTAO_RESULTADO).assertDoesNotExist()
    }

    @Test
    fun `deve desistir pelo lado escolhido so depois de confirmar`() {
        jogar("e2e4")

        // "Continuar jogando" fecha o diálogo sem mudar nada
        compose.onNodeWithText(texto(R.string.partida_desistir)).performClick()
        compose.onNodeWithText(texto(R.string.dialogo_continuar)).performClick()
        viewModel.uiState.value.resultado
            .shouldBeNull()

        // As brancas desistem mesmo com a vez das pretas (modo local)
        compose.onNodeWithText(texto(R.string.partida_desistir)).performClick()
        compose.onNodeWithText(texto(R.string.desistir_brancas)).performClick()

        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Abandono(Cor.BRANCA)
        compose.onNodeWithText(texto(R.string.resultado_titulo_abandono)).assertIsDisplayed()
    }

    @Test
    fun `deve empatar quando o outro lado aceita a oferta`() {
        // Recusar mantém a partida
        compose.onNodeWithText(texto(R.string.partida_empate)).performClick()
        compose.onNodeWithText(texto(R.string.empate_brancas_oferecem)).assertIsDisplayed()
        compose.onNodeWithText(texto(R.string.empate_recusar)).performClick()
        viewModel.uiState.value.resultado
            .shouldBeNull()

        compose.onNodeWithText(texto(R.string.partida_empate)).performClick()
        compose.onNodeWithText(texto(R.string.empate_aceitar)).performClick()

        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.ACORDO)
        compose.onNodeWithText(texto(R.string.resultado_empate_acordo)).assertIsDisplayed()
    }

    @Test
    fun `deve oferecer o pedido de empate quando a posicao se repete tres vezes`() {
        // Cavalos vão e voltam duas vezes: a posição inicial aparece pela terceira vez
        jogar("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8")

        compose.onNodeWithText(texto(R.string.partida_empate)).performClick()
        compose.onNodeWithText(texto(R.string.empate_pedir_repeticao)).performClick()

        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.REPETICAO_TRIPLA)
        compose.onNodeWithText(texto(R.string.resultado_empate_tripla)).assertIsDisplayed()
    }
}

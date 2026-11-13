package io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.R
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Pgn
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File

/**
 * Histórico na tela (passo 28): o cartão mostra como a partida terminou, "Compartilhar PGN" entrega
 * um PGN que o leitor consegue abrir, e o Sharesheet recebe o arquivo `.pgn` pelo `FileProvider`.
 */
@RunWith(AndroidJUnit4::class)
class TelaHistoricoTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val repositorio = RepositorioEmMemoria()
    private val mate = listOf("f2f3", "e7e5", "g2g4", "d8h4")

    // Criado fora do setContent: o lint não deixa construir ViewModel dentro de um composable
    private val viewModel by lazy { HistoricoViewModel(repositorio) }

    private fun texto(
        id: Int,
        vararg args: Any,
    ) = contexto.getString(id, *args)

    private fun gravarMate(): Long =
        runBlocking {
            val partida =
                PartidaSalva(
                    controle = ControleDeTempo.CINCO_MAIS_TRES,
                    girar = false,
                    semente = 1L,
                    fenInicial = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                )
            val id = repositorio.iniciar(partida)
            repositorio.salvar(partida.copy(id = id, lances = mate, resultado = ResultadoPartida.XequeMate(Cor.PRETA)))
            id
        }

    @Test
    fun `deve mostrar a partida e compartilhar um PGN valido`() {
        // Dado
        val id = gravarMate()
        val enviados = mutableListOf<Pair<String, String>>()
        compose.setContent {
            XadrezBruxoTheme {
                TelaHistorico(
                    onVoltar = {},
                    viewModel = viewModel,
                    compartilhar = { _, arquivo, pgn, _ -> enviados += arquivo to pgn },
                )
            }
        }
        val vitoria =
            texto(R.string.historico_vitoria, texto(R.string.historico_pretas), texto(R.string.historico_motivo_mate))
        compose.onNodeWithText(vitoria).assertIsDisplayed()

        // Quando
        compose
            .onNode(
                hasText(texto(R.string.historico_compartilhar)) and
                    hasAnyAncestor(hasTestTag(TAG_PARTIDA_NO_HISTORICO + id)),
            ).performClick()
        compose.waitForIdle()

        // Então: o arquivo .pgn tem a partida, e o PGN se lê de volta
        val (arquivo, pgn) = enviados.single()
        arquivo shouldBe "xadrezbruxo-$id.pgn"
        val partida = requireNotNull(Pgn.ler(pgn).valorOuNull()).single()
        partida.lances.map { it.uci } shouldBe mate
        partida.resultado shouldBe "0-1"
        partida.cabecalhos["TimeControl"] shouldBe "300+3"
    }

    @Test
    fun `deve avisar quando nao ha partidas`() {
        compose.setContent {
            XadrezBruxoTheme { TelaHistorico(onVoltar = {}, viewModel = viewModel) }
        }

        compose.onNodeWithText(texto(R.string.historico_vazio)).assertIsDisplayed()
    }

    @Test
    fun `deve abrir o Sharesheet com o arquivo pgn`() {
        // O FileProvider compara caminhos com "/": no Windows o Robolectric usa "\" e ele recusa o
        // arquivo. O teste roda no CI (Linux); no Windows, o emulador confere o mesmo (doc 09)
        assumeFalse(File.separatorChar == '\\')
        val pgn = "[Event \"?\"]\n\n1. e4 *\n"

        compartilharPgn(contexto, "teste.pgn", pgn, "Enviar")

        val seletor = requireNotNull(shadowOf(contexto as Application).nextStartedActivity)
        seletor.action shouldBe Intent.ACTION_CHOOSER
        val envio = requireNotNull(IntentCompat.getParcelableExtra(seletor, Intent.EXTRA_INTENT, Intent::class.java))
        envio.type shouldBe TIPO_PGN
        val uri = requireNotNull(IntentCompat.getParcelableExtra(envio, Intent.EXTRA_STREAM, Uri::class.java))
        requireNotNull(contexto.contentResolver.openInputStream(uri)).bufferedReader().readText() shouldBe pgn
    }
}

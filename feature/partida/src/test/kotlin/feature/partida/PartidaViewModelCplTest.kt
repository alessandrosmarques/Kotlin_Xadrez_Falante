package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.pedirDicaDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorSomenteTexto
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * Avaliação dos lances do jogador (CPL, passo 34) no `PartidaViewModel`, com o [AnalisadorFalso]
 * (CPL = índice do lance × 10, para saber de qual lance veio cada número).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelCplTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val analisador = AnalisadorFalso()
    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())

    private fun novoViewModel(
        salvo: SavedStateHandle = SavedStateHandle(),
        visivel: Boolean = true,
    ): PartidaViewModel =
        PartidaViewModel(
            salvo,
            RepositorioEmMemoria(),
            RelogioMonotonico { 0L },
            AdversarioFalso(),
            balanceamento,
            analisador,
            pedirDicaDeTeste(),
            requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
            FalasDeTeste(),
            ReprodutorSomenteTexto,
            ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)),
            ExercitoEmMemoria(),
        ).also { if (visivel) it.processar(PartidaIntent.Retomar) }

    private fun PartidaViewModel.jogar(vararg ucis: String) {
        for (uci in ucis) {
            val lance = GeradorLegal.lances(uiState.value.posicao).single { it.uci == uci }
            processar(PartidaIntent.Jogar(lance))
        }
    }

    @Test
    fun `deve avaliar cada lance dos dois lados com 2 jogadores`() {
        val viewModel = novoViewModel()

        viewModel.jogar("e2e4", "e7e5")

        viewModel.uiState.value.cplPorLance shouldBe mapOf(0 to 0, 1 to 10)
    }

    @Test
    fun `deve avaliar so os lances do jogador contra a IA`() {
        // Dado: o jogador de brancas contra o Aprendiz (que responde na hora)
        val salvo =
            SavedStateHandle(
                mapOf(
                    ARGUMENTO_NIVEL_IA to 1,
                    ARGUMENTO_COR_DO_JOGADOR to EscolhaDeCor.BRANCAS.codigo,
                ),
            )
        val viewModel = novoViewModel(salvo)

        // Quando: dois lances do jogador, cada um respondido pelo computador
        viewModel.jogar("e2e4")
        viewModel.jogar("g1f3")

        // Então: só os lances 0 e 2 (do jogador) foram avaliados
        analisador.pedidos shouldBe listOf("e2e4", "g1f3")
        viewModel.uiState.value.cplPorLance.keys shouldBe setOf(0, 2)
    }

    @Test
    fun `nao deve analisar com a tela fora de vista e deve analisar ao voltar`() {
        // Dado: a tela ainda não está visível
        val viewModel = novoViewModel(visivel = false)
        viewModel.jogar("e2e4")
        analisador.pedidos shouldBe emptyList()

        // Quando
        viewModel.processar(PartidaIntent.Retomar)

        // Então
        viewModel.uiState.value.cplPorLance shouldBe mapOf(0 to 0)
    }

    @Test
    fun `deve cancelar a analise ao desfazer e esquecer o lance desfeito`() {
        // Dado: a análise de e4 está em andamento
        val viewModel = novoViewModel()
        analisador.segurar = true
        viewModel.jogar("e2e4")

        // Quando
        viewModel.processar(PartidaIntent.Desfazer)
        analisador.soltar()

        // Então: a resposta atrasada não vale para lance nenhum
        viewModel.uiState.value.cplPorLance
            .shouldBeEmpty()
    }

    @Test
    fun `deve manter o cpl dos lances que nao foram desfeitos`() {
        val viewModel = novoViewModel()
        viewModel.jogar("e2e4", "e7e5", "g1f3")

        viewModel.processar(PartidaIntent.Desfazer)

        viewModel.uiState.value.cplPorLance shouldBe mapOf(0 to 0, 1 to 10)
    }

    @Test
    fun `deve analisar de novo o lance que estava na fila quando a tela saiu de vista`() {
        // Dado: a análise de e4 é interrompida porque a tela saiu de vista
        val viewModel = novoViewModel()
        analisador.segurar = true
        viewModel.jogar("e2e4")
        viewModel.processar(PartidaIntent.Pausar)

        // Quando
        analisador.soltar()
        viewModel.processar(PartidaIntent.Retomar)

        // Então: o lance foi pedido de novo e ficou avaliado
        analisador.pedidos shouldBe listOf("e2e4", "e2e4")
        viewModel.uiState.value.cplPorLance shouldBe mapOf(0 to 0)
    }

    @Test
    fun `deve comecar a nova partida sem avaliacoes`() {
        val viewModel = novoViewModel()
        viewModel.jogar("e2e4")

        viewModel.processar(PartidaIntent.NovaPartida)

        viewModel.uiState.value.cplPorLance
            .shouldBeEmpty()
    }
}

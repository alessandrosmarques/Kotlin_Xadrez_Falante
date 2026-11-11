package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * `PartidaViewModel` (passo 24) com Turbine: cada intenção produz o estado de tela esperado. As
 * regras ficam no domínio; aqui só se confere o fluxo intenção → caso de uso → estado.
 */
class PartidaViewModelTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal()

    private fun lance(
        posicao: Posicao,
        uci: String,
    ): Lance = GeradorLegal.lances(posicao).single { it.uci == uci }

    /** Joga os lances em UCI pelo ViewModel, como o tabuleiro faria. */
    private fun PartidaViewModel.jogar(vararg ucis: String) {
        for (uci in ucis) processar(PartidaIntent.Jogar(lance(uiState.value.posicao, uci)))
    }

    @Test
    fun `deve comecar na posicao inicial sem nada para desfazer`() {
        val estado = PartidaViewModel(SavedStateHandle()).uiState.value

        estado.posicao shouldBe Posicao.inicial()
        estado.vez shouldBe Cor.BRANCA
        estado.podeDesfazer shouldBe false
        estado.resultado.shouldBeNull()
    }

    @Test
    fun `deve emitir o novo estado a cada lance`() =
        runTest(principal.dispatcher) {
            // Dado
            val viewModel = PartidaViewModel(SavedStateHandle())

            viewModel.uiState.test {
                awaitItem().vez shouldBe Cor.BRANCA

                // Quando
                viewModel.jogar("e2e4")

                // Então
                val depois = awaitItem()
                depois.vez shouldBe Cor.PRETA
                depois.ultimoLance?.uci shouldBe "e2e4"
                depois.podeDesfazer shouldBe true
            }
        }

    @Test
    fun `nao deve mudar nada com lance ilegal`() =
        runTest(principal.dispatcher) {
            val viewModel = PartidaViewModel(SavedStateHandle())
            val ilegal = Lance(requireNotNull(Casa.doNome("e2")), requireNotNull(Casa.doNome("e5")))

            viewModel.uiState.test {
                val antes = awaitItem()
                viewModel.processar(PartidaIntent.Jogar(ilegal))
                viewModel.processar(PartidaIntent.Desfazer)

                // Nenhum estado novo: o jogador não é punido pelo toque errado
                expectNoEvents()
                viewModel.uiState.value shouldBe antes
            }
        }

    @Test
    fun `deve desfazer voltando ao estado anterior`() =
        runTest(principal.dispatcher) {
            val viewModel = PartidaViewModel(SavedStateHandle())
            viewModel.jogar("e2e4")

            viewModel.uiState.test {
                val comLance = awaitItem()
                viewModel.jogar("e7e5")
                awaitItem()

                viewModel.processar(PartidaIntent.Desfazer)

                awaitItem() shouldBe comLance
            }
        }

    @Test
    fun `deve mostrar o mate e recusar lances depois`() {
        val viewModel = PartidaViewModel(SavedStateHandle())

        viewModel.jogar("f2f3", "e7e5", "g2g4", "d8h4")

        viewModel.uiState.value.resultado shouldBe ResultadoPartida.XequeMate(Cor.PRETA)
        viewModel.uiState.value.emXeque shouldBe true
        viewModel.uiState.value.empatesDisponiveis
            .shouldBeEmpty()
    }

    @Test
    fun `deve abandonar pela cor de quem joga e comecar de novo`() {
        val viewModel = PartidaViewModel(SavedStateHandle())
        viewModel.jogar("e2e4")

        viewModel.processar(PartidaIntent.Abandonar)
        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Abandono(Cor.PRETA)

        viewModel.processar(PartidaIntent.NovaPartida)
        viewModel.uiState.value.posicao shouldBe Posicao.inicial()
        viewModel.uiState.value.resultado
            .shouldBeNull()
    }

    @Test
    fun `deve oferecer e aceitar o empate por tripla repeticao`() {
        val viewModel = PartidaViewModel(SavedStateHandle())

        viewModel.jogar("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8")
        viewModel.uiState.value.empatesDisponiveis shouldBe setOf(Reivindicacao.REPETICAO_TRIPLA)

        viewModel.processar(PartidaIntent.PedirEmpate(Reivindicacao.REPETICAO_TRIPLA))
        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.REPETICAO_TRIPLA)
    }

    @Test
    fun `deve restaurar a partida e o encerramento quando o processo e recriado`() {
        // Dado: uma partida jogada e abandonada, com o estado salvo
        val salvo = SavedStateHandle()
        val original = PartidaViewModel(salvo)
        original.jogar("e2e4", "e7e5")
        original.processar(PartidaIntent.CombinarEmpate)

        // Quando: o ViewModel é recriado com o mesmo SavedStateHandle
        val restaurado = PartidaViewModel(salvo)

        // Então
        restaurado.uiState.value shouldBe original.uiState.value
        restaurado.uiState.value.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.ACORDO)
    }
}

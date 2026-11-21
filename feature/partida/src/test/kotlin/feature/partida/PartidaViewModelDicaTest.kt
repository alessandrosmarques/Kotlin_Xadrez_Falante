package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.MotorDeDicasFalso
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
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * A dica no `PartidaViewModel` (passo 41), com o [MotorDeDicasFalso] (o primeiro lance legal que o
 * pedido permite). Por ora todas as peças estão no nível 1 e com confiança 60: XP e confiança
 * entram na partida no passo 42.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelDicaTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val motor = MotorDeDicasFalso()
    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())

    private fun novoViewModel(salvo: SavedStateHandle = SavedStateHandle()): PartidaViewModel =
        PartidaViewModel(
            salvo,
            RepositorioEmMemoria(),
            RelogioMonotonico { 0L },
            AdversarioFalso(),
            balanceamento,
            AnalisadorFalso(),
            pedirDicaDeTeste(motor),
            requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
            FalasDeTeste(),
            ReprodutorSomenteTexto,
            ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)),
            ExercitoEmMemoria(),
        ).also { it.processar(PartidaIntent.Retomar) }

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun PartidaViewModel.jogar(uci: String) {
        processar(PartidaIntent.Jogar(GeradorLegal.lances(uiState.value.posicao).single { it.uci == uci }))
    }

    @Test
    fun `deve dar a dica da peca selecionada com o nome do personagem`() {
        val viewModel = novoViewModel()

        viewModel.processar(PartidaIntent.SelecionarPeca(casa("g1")))
        viewModel.processar(PartidaIntent.PedirDica)

        val dica = viewModel.uiState.value.dica
        dica?.quem shouldBe "Galopante"
        // Nível 1: só os lances do próprio cavalo
        motor.pedidos
            .last()
            .lancesProcurados
            .map { it.origem }
            .toSet() shouldBe setOf(casa("g1"))
        dica?.lanceSan shouldBe "Ch3"
        viewModel.uiState.value.buscandoDica shouldBe false
    }

    @Test
    fun `sem peca selecionada deve aconselhar o rei, que no comeco nao tem lance`() {
        val viewModel = novoViewModel()

        viewModel.processar(PartidaIntent.PedirDica)

        viewModel.uiState.value.dica
            ?.quem shouldBe "Dom Tibúrcio"
        viewModel.uiState.value.dica
            ?.lanceSan
            .shouldBeNull()
    }

    @Test
    fun `deve apagar a dica no lance e ao tocar noutra peca`() {
        val viewModel = novoViewModel()
        viewModel.processar(PartidaIntent.SelecionarPeca(casa("g1")))
        viewModel.processar(PartidaIntent.PedirDica)

        viewModel.processar(PartidaIntent.SelecionarPeca(casa("b1")))
        val depoisDeTrocar = viewModel.uiState.value.dica
        viewModel.processar(PartidaIntent.PedirDica)
        viewModel.jogar("b1c3")

        // Tocar no outro cavalo apaga a dica do primeiro; ele pode oferecer a dele sozinho (10%)
        (depoisDeTrocar == null || (depoisDeTrocar.espontanea && depoisDeTrocar.quem == "Pé-de-Vento")) shouldBe true
        viewModel.uiState.value.dica
            .shouldBeNull()
    }

    @Test
    fun `nao deve pedir dica na vez do computador`() {
        // Dado: o jogador de pretas contra o Aprendiz; o falso só responde quando o teste mandar
        val salvo =
            SavedStateHandle(mapOf(ARGUMENTO_NIVEL_IA to 1, ARGUMENTO_COR_DO_JOGADOR to EscolhaDeCor.PRETAS.codigo))
        val viewModel =
            PartidaViewModel(
                salvo,
                RepositorioEmMemoria(),
                RelogioMonotonico { 0L },
                AdversarioFalso().apply { segurar = true },
                balanceamento,
                AnalisadorFalso(),
                pedirDicaDeTeste(motor),
                requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
                FalasDeTeste(),
                ReprodutorSomenteTexto,
                ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)),
                ExercitoEmMemoria(),
            ).also { it.processar(PartidaIntent.Retomar) }

        viewModel.processar(PartidaIntent.PedirDica)

        viewModel.uiState.value.pensando shouldBe true
        viewModel.uiState.value.dica
            .shouldBeNull()
        motor.pedidos shouldBe emptyList()
    }
}

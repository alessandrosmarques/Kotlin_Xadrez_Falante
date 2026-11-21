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
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.AssuntoDoGuia
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * A primeira partida guiada (passo 52): na primeira partida as peças do jogador se apresentam em
 * balões; ver até o fim ou pular grava que o guia foi visto, e ele não volta.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelGuiaTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())
    private val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun novoViewModel(
        configuracoes: ConfiguracoesEmMemoria,
        cor: EscolhaDeCor = EscolhaDeCor.BRANCAS,
    ): PartidaViewModel =
        PartidaViewModel(
            SavedStateHandle(mapOf(ARGUMENTO_NIVEL_IA to 1, ARGUMENTO_COR_DO_JOGADOR to cor.codigo)),
            RepositorioEmMemoria(),
            RelogioMonotonico { 0L },
            AdversarioFalso(),
            balanceamento,
            AnalisadorFalso(),
            pedirDicaDeTeste(),
            catalogos,
            FalasDeTeste(),
            ReprodutorSomenteTexto,
            configuracoes,
            ExercitoEmMemoria(),
        ).also { it.processar(PartidaIntent.Retomar) }

    @Test
    fun `deve apresentar as pecas na primeira partida e gravar ao terminar`() {
        val configuracoes = ConfiguracoesEmMemoria()
        val viewModel = novoViewModel(configuracoes)

        val primeiro =
            viewModel.uiState.value.guia
                .shouldNotBeNull()
        primeiro.assunto shouldBe AssuntoDoGuia.OPINIAO
        primeiro.quem shouldBe "Dom Tibúrcio"
        primeiro.casa shouldBe casa("e1")
        primeiro.numero shouldBe 1
        primeiro.total shouldBe 5
        // Enquanto as peças falam, o tabuleiro espera
        viewModel.uiState.value.tabuleiroLiberado shouldBe false

        val assuntos =
            (1..4).map {
                viewModel.processar(PartidaIntent.AvancarGuia)
                viewModel.uiState.value.guia
                    ?.assunto
            }
        viewModel.processar(PartidaIntent.AvancarGuia)

        assuntos shouldBe listOf(AssuntoDoGuia.CONFIANCA, AssuntoDoGuia.RECUSA, AssuntoDoGuia.DICA, AssuntoDoGuia.ROSTO)
        viewModel.uiState.value.guia
            .shouldBeNull()
        viewModel.uiState.value.tabuleiroLiberado shouldBe true
        configuracoes.atuais.guiaVisto shouldBe true
    }

    @Test
    fun `deve pular o guia e nao mostrar de novo`() {
        val configuracoes = ConfiguracoesEmMemoria()
        val viewModel = novoViewModel(configuracoes)

        viewModel.processar(PartidaIntent.PularGuia)

        viewModel.uiState.value.guia
            .shouldBeNull()
        configuracoes.atuais.guiaVisto shouldBe true
        novoViewModel(configuracoes)
            .uiState.value.guia
            .shouldBeNull()
    }

    @Test
    fun `deve apresentar as pecas do lado do jogador quando ele joga de pretas`() {
        val viewModel = novoViewModel(ConfiguracoesEmMemoria(), EscolhaDeCor.PRETAS)

        viewModel.uiState.value.guia
            ?.casa shouldBe casa("e8")
    }

    @Test
    fun `nao deve guiar quem ja viu`() {
        val viewModel = novoViewModel(ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)))

        viewModel.uiState.value.guia
            .shouldBeNull()
    }
}

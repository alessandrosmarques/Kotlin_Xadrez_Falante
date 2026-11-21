package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.pedirDicaDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorSomenteTexto
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** Os perfis na partida (passo 53). Critério do passo: o XP de um perfil não afeta o outro. */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelPerfilTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())
    private val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())
    private val repositorio = RepositorioEmMemoria()

    private val exercito = ExercitoEmMemoria(repositorio)

    private fun novoViewModel(perfil: Long): PartidaViewModel =
        PartidaViewModel(
            SavedStateHandle(mapOf(ARGUMENTO_NIVEL_IA to 1, ARGUMENTO_COR_DO_JOGADOR to EscolhaDeCor.BRANCAS.codigo)),
            repositorio,
            RelogioMonotonico { 0L },
            AdversarioFalso(),
            balanceamento,
            AnalisadorFalso(),
            pedirDicaDeTeste(),
            catalogos,
            FalasDeTeste(),
            ReprodutorSomenteTexto,
            ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true, perfilAtivo = perfil)),
            exercito,
        ).also { it.processar(PartidaIntent.Retomar) }

    private fun PartidaViewModel.jogar(uci: String) {
        processar(PartidaIntent.Jogar(GeradorLegal.lances(uiState.value.posicao).single { it.uci == uci }))
    }

    @Test
    fun `deve guardar o XP so no exercito do perfil que joga`() {
        // Dado: o perfil 1 com um exército experiente
        val experiente =
            ExercitoSalvo(
                ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 60 }),
                XpDoExercito(IdPersonagem.TODOS.associateWith { 900 }),
            )
        repositorio.exercitos[PERFIL_PADRAO] = experiente

        // Quando: o perfil 2 joga
        val viewModel = novoViewModel(perfil = 2L)
        viewModel.jogar("e2e4")

        // Então: o perfil 2 começou do zero (5 de participar + 2 do lance) e o perfil 1 ficou igual
        val doPerfil2 = repositorio.exercitos[2L].shouldNotBeNull()
        doPerfil2.xp.de(requireNotNull(IdPersonagem.doCodigo("peao-e2"))) shouldBe 7
        repositorio.exercitos[PERFIL_PADRAO] shouldBe experiente
        repositorio.gravadas.last().perfilId shouldBe 2L
    }

    @Test
    fun `deve abrir cada perfil com o proprio exercito`() {
        val viewModel = novoViewModel(perfil = 3L)

        // O painel do perfil 3, sem exército guardado, mostra o nível 1 de um exército novo
        val cavalo = requireNotNull(IdPersonagem.doCodigo("cavalo-g1"))
        viewModel.processar(PartidaIntent.SelecionarPeca(cavalo.casaInicial(Cor.BRANCA)))

        viewModel.uiState.value.personalidade.painel
            ?.nivel shouldBe 1
        repositorio.gravadas.last().perfilId shouldBe 3L
    }

    /** Passo 54: o apelido dado na tela do exército aparece na partida. */
    @Test
    fun `deve mostrar o apelido do perfil no painel da peca`() {
        val cavalo = requireNotNull(IdPersonagem.doCodigo("cavalo-g1"))
        kotlinx.coroutines.runBlocking { exercito.renomear(2L, cavalo, "Relâmpago") }
        val viewModel = novoViewModel(perfil = 2L)

        viewModel.processar(PartidaIntent.SelecionarPeca(cavalo.casaInicial(Cor.BRANCA)))

        viewModel.uiState.value.personalidade.painel
            ?.nome shouldBe "Relâmpago"
    }

    /** Passo 56: o exército do perfil veste as skins escolhidas na tela do exército. */
    @Test
    fun `deve vestir so o exercito do perfil com as skins escolhidas`() {
        val cavalo = requireNotNull(IdPersonagem.doCodigo("cavalo-g1"))
        kotlinx.coroutines.runBlocking { exercito.trocarSkin(2L, listOf(cavalo), SkinDaPeca.BRUXARIA) }
        val viewModel = novoViewModel(perfil = 2L)

        viewModel.processar(PartidaIntent.SelecionarPeca(cavalo.casaInicial(Cor.BRANCA)))

        val personalidade = viewModel.uiState.value.personalidade
        personalidade.skins shouldBe mapOf(cavalo.casaInicial(Cor.BRANCA) to SkinDaPeca.BRUXARIA)
        personalidade.painel?.skin shouldBe SkinDaPeca.BRUXARIA
    }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.exercito

import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** A tela do exército (passo 54): as fichas do perfil que joga, renomear e reiniciar. */
@OptIn(ExperimentalCoroutinesApi::class)
class ExercitoViewModelTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())
    private val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())
    private val partidas = RepositorioEmMemoria()
    private val exercito = ExercitoEmMemoria(partidas) { HistoricoDoExercito(vitorias = 3, empates = 1, derrotas = 2) }

    private val cavalo = requireNotNull(IdPersonagem.doCodigo("cavalo-g1"))

    private fun novoViewModel(perfil: Long = 2L) =
        ExercitoViewModel(
            partidas,
            exercito,
            ConfiguracoesEmMemoria(Configuracoes(perfilAtivo = perfil)),
            catalogos,
            balanceamento,
        )

    @Test
    fun `deve mostrar as 16 fichas do perfil que joga com o historico`() =
        runTest {
            partidas.exercitos[2L] =
                ExercitoSalvo(
                    ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 80 }),
                    XpDoExercito(IdPersonagem.TODOS.associateWith { 0 } + (cavalo to 350)),
                )
            val viewModel = novoViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }

            val estado = viewModel.estado.value.shouldNotBeNull()

            estado.fichas.size shouldBe 16
            estado.moral shouldBe 80
            estado.historico.partidas shouldBe 6
            val galopante = estado.fichas.single { it.id == cavalo }
            galopante.nome shouldBe "Galopante"
            galopante.sotaque shouldBe "Gaúcho"
            galopante.nivel shouldBe 3
            galopante.xpDoProximo shouldBe 700
            galopante.confianca shouldBe 80
        }

    @Test
    fun `deve mostrar o apelido e voltar ao nome do elenco com o nome vazio`() =
        runTest {
            val viewModel = novoViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }

            viewModel.renomear(cavalo, "  Relâmpago  ")
            val renomeado =
                viewModel.estado.value
                    ?.fichas
                    ?.single { it.id == cavalo }
            viewModel.renomear(cavalo, "")
            val original =
                viewModel.estado.value
                    ?.fichas
                    ?.single { it.id == cavalo }

            renomeado?.nome shouldBe "Relâmpago"
            renomeado?.nomeDoElenco shouldBe "Galopante"
            original?.nome shouldBe "Galopante"
        }

    @Test
    fun `deve vestir uma peca e depois o exercito inteiro so no perfil que joga`() =
        runTest {
            val viewModel = novoViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }

            viewModel.vestir(listOf(cavalo), SkinDaPeca.BRUXARIA)
            val umaSo =
                viewModel.estado.value
                    .shouldNotBeNull()
                    .fichas
            viewModel.vestir(IdPersonagem.TODOS, SkinDaPeca.BRUXARIA)
            val todas =
                viewModel.estado.value
                    .shouldNotBeNull()
                    .fichas

            umaSo.filter { it.skin == SkinDaPeca.BRUXARIA }.map { it.id } shouldBe listOf(cavalo)
            todas.all { it.skin == SkinDaPeca.BRUXARIA } shouldBe true
            exercito.skins(1L).first() shouldBe emptyMap()
        }

    @Test
    fun `deve zerar a confianca e o XP ao reiniciar, so do perfil que joga`() =
        runTest {
            val veterano =
                ExercitoSalvo(
                    ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 15 }),
                    XpDoExercito(IdPersonagem.TODOS.associateWith { 900 }),
                )
            partidas.exercitos[2L] = veterano
            partidas.exercitos[1L] = veterano
            val viewModel = novoViewModel()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }

            viewModel.reiniciar()

            val estado = viewModel.estado.value.shouldNotBeNull()
            estado.moral shouldBe 60
            estado.fichas.forEach {
                it.xp shouldBe 0
                it.nivel shouldBe 1
            }
            exercito.reiniciados shouldBe listOf(2L)
            partidas.exercitos[1L] shouldBe veterano
        }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz

import androidx.lifecycle.SavedStateHandle
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.EstadoDaGravacao
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalaParaGravar
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.GravacoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.GravadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** Registra o que a tela mandou tocar: `original:<id>` ou `minha:<id>`. */
private class ReprodutorDeTeste : ReprodutorDeFala {
    val tocados = mutableListOf<String>()
    var paradas = 0

    override fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        tocados += "minha:$id"
        return true
    }

    override fun tocarOriginal(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        tocados += "original:$id"
        return true
    }

    override fun parar() {
        paradas++
    }
}

/** A tela da voz do jogador numa peça (ADR-012). */
@OptIn(ExperimentalCoroutinesApi::class)
class VozDaPecaViewModelTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())
    private val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())
    private val exercito = ExercitoEmMemoria(RepositorioEmMemoria()) { HistoricoDoExercito() }
    private val rei = requireNotNull(IdPersonagem.doCodigo("rei-e1"))
    private val falas =
        FalasDeTeste().apply {
            paraGravar =
                mapOf(
                    rei to
                        listOf(
                            FalaParaGravar("arcaico.recusa.001", SituacaoDaFala.RECUSA, "Não irei."),
                            FalaParaGravar("arcaico.recusa.002", SituacaoDaFala.RECUSA, "Jamais!"),
                            FalaParaGravar("arcaico.dica.001", SituacaoDaFala.DICA, "Atentai à casa."),
                        ),
                )
        }
    private val gravacoes = GravacoesEmMemoria()
    private val gravador = GravadorFalso(gravacoes)
    private val reprodutor = ReprodutorDeTeste()
    private val configuracoes = ConfiguracoesEmMemoria(Configuracoes(perfilAtivo = 2L))

    private fun TestScope.novoViewModel(): VozDaPecaViewModel =
        VozDaPecaViewModel(
            SavedStateHandle(mapOf(ARGUMENTO_PECA to "rei-e1")),
            falas,
            gravacoes,
            gravador,
            reprodutor,
            configuracoes,
            exercito,
            catalogos,
            balanceamento,
        ).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }
        }

    @Test
    fun `deve listar as falas da peca por situacao, com o progresso do perfil`() =
        runTest {
            gravacoes.guardar(2L, rei, "arcaico.dica.001")
            gravacoes.guardar(3L, rei, "arcaico.recusa.001")

            val estado = novoViewModel().estado.value.shouldNotBeNull()

            estado.nome shouldBe "Rei"
            estado.grupos.map { it.situacao } shouldBe listOf(SituacaoDaFala.RECUSA, SituacaoDaFala.DICA)
            estado.total shouldBe 3
            // A gravação do perfil 3 não conta no perfil 2
            estado.gravadas shouldBe 1
            estado.grupos
                .flatMap { it.falas }
                .single { it.gravada }
                .id shouldBe "arcaico.dica.001"
        }

    @Test
    fun `deve mostrar o apelido da peca no titulo`() =
        runTest {
            exercito.renomear(2L, rei, "Tibúrcio")

            novoViewModel()
                .estado.value
                .shouldNotBeNull()
                .nome shouldBe "Tibúrcio"
        }

    @Test
    fun `gravar, ouvir e salvar guarda a fala no perfil que joga`() =
        runTest {
            val viewModel = novoViewModel()

            viewModel.gravar("arcaico.recusa.002")
            viewModel.estado.value.shouldNotBeNull().apply {
                emGravacao shouldBe "arcaico.recusa.002"
                gravacao shouldBe EstadoDaGravacao.Gravando(0, balanceamento.falas.limiteDaVozDoJogadorMs)
            }
            viewModel.parar()
            viewModel.estado.value
                .shouldNotBeNull()
                .gravacao
                .shouldBeInstanceOf<EstadoDaGravacao.Rascunho>()
            viewModel.ouvirRascunho()
            viewModel.salvar()

            gravador.rascunhosOuvidos shouldBe 1
            gravacoes.gravadas(2L, rei) shouldBe setOf("arcaico.recusa.002")
            viewModel.estado.value.shouldNotBeNull().apply {
                emGravacao.shouldBeNull()
                gravadas shouldBe 1
            }
        }

    @Test
    fun `regravar comeca de novo a mesma fala e cancelar nao guarda nada`() =
        runTest {
            val viewModel = novoViewModel()

            viewModel.gravar("arcaico.recusa.001")
            viewModel.parar()
            viewModel.regravar()
            viewModel.estado.value.shouldNotBeNull().apply {
                emGravacao shouldBe "arcaico.recusa.001"
                gravacao.shouldBeInstanceOf<EstadoDaGravacao.Gravando>()
            }
            viewModel.parar()
            viewModel.descartar()

            gravacoes.gravadas(2L, rei) shouldBe emptySet()
            viewModel.estado.value
                .shouldNotBeNull()
                .emGravacao
                .shouldBeNull()
        }

    @Test
    fun `sem microfone ou so com silencio, nada e salvo`() =
        runTest {
            val viewModel = novoViewModel()

            gravador.microfoneLivre = false
            viewModel.gravar("arcaico.recusa.001")
            viewModel.estado.value
                .shouldNotBeNull()
                .gravacao shouldBe EstadoDaGravacao.SemMicrofone

            gravador.microfoneLivre = true
            gravador.duracaoDoRascunhoMs = 0
            viewModel.gravar("arcaico.recusa.001")
            viewModel.parar()
            viewModel.salvar()

            viewModel.estado.value.shouldNotBeNull().apply {
                gravacao shouldBe EstadoDaGravacao.Muda
                naoSalvou shouldBe true
            }
            gravacoes.gravadas(2L, rei) shouldBe emptySet()
        }

    @Test
    fun `ouvir a original e a minha pedem a voz certa ao reprodutor`() =
        runTest {
            val viewModel = novoViewModel()

            viewModel.ouvirOriginal("arcaico.dica.001")
            viewModel.ouvirMinha("arcaico.dica.001")

            reprodutor.tocados shouldBe listOf("original:arcaico.dica.001", "minha:arcaico.dica.001")
        }

    @Test
    fun `apagar uma fala ou todas volta a voz padrao so no perfil que joga`() =
        runTest {
            listOf(
                "arcaico.recusa.001",
                "arcaico.recusa.002",
                "arcaico.dica.001",
            ).forEach { gravacoes.guardar(2L, rei, it) }
            gravacoes.guardar(3L, rei, "arcaico.dica.001")
            val viewModel = novoViewModel()

            viewModel.apagar("arcaico.recusa.001")
            viewModel.estado.value
                .shouldNotBeNull()
                .gravadas shouldBe 2
            viewModel.apagarTodas()

            viewModel.estado.value
                .shouldNotBeNull()
                .gravadas shouldBe 0
            gravacoes.gravadas(3L, rei) shouldBe setOf("arcaico.dica.001")
        }

    @Test
    fun `sair de vista para a gravacao e o audio`() =
        runTest {
            val viewModel = novoViewModel()
            viewModel.gravar("arcaico.recusa.001")

            viewModel.saiuDeVista()

            viewModel.estado.value.shouldNotBeNull().apply {
                gravacao shouldBe EstadoDaGravacao.Parada
                emGravacao.shouldBeNull()
            }
            reprodutor.paradas shouldBe 2
        }
}

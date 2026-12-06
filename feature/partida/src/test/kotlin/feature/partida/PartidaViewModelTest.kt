package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.pedirDicaDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorSomenteTexto
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * `PartidaViewModel` (passo 24) com Turbine: cada intenção produz o estado de tela esperado. As
 * regras ficam no domínio; aqui só se confere o fluxo intenção → caso de uso → estado, e a
 * gravação no repositório (passo 27). `UnconfinedTestDispatcher`, `testScheduler` e o avanço do
 * tempo virtual ainda são experimentais no kotlinx-coroutines-test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelTest {
    // Imediato: a carga da partida (repositório em memória) termina dentro do construtor
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val repositorio = RepositorioEmMemoria()
    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())

    private fun novoViewModel(
        salvo: SavedStateHandle = SavedStateHandle(),
        agora: () -> Long = { 0L },
    ) = PartidaViewModel(
        salvo,
        repositorio,
        RelogioMonotonico {
            agora()
        },
        AdversarioFalso(),
        balanceamento,
        AnalisadorFalso(),
        pedirDicaDeTeste(),
        requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
        FalasDeTeste(),
        ReprodutorSomenteTexto,
        ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)),
        ExercitoEmMemoria(),
    )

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
        val estado = novoViewModel().uiState.value

        estado.posicao shouldBe Posicao.inicial()
        estado.vez shouldBe Cor.BRANCA
        estado.podeDesfazer shouldBe false
        estado.resultado.shouldBeNull()
    }

    @Test
    fun `deve emitir o novo estado a cada lance`() =
        runTest(principal.dispatcher) {
            // Dado
            val viewModel = novoViewModel()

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
            val viewModel = novoViewModel()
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
            val viewModel = novoViewModel()
            viewModel.jogar("e2e4")

            viewModel.uiState.test {
                val comLance = awaitItem()
                viewModel.jogar("e7e5")
                awaitItem()

                viewModel.processar(PartidaIntent.Desfazer)

                // O balão é passageiro: desfazer cala o que se falava (o comentário do lance, 02/12/2026)
                awaitItem().copy(balao = null) shouldBe comLance.copy(balao = null)
            }
        }

    @Test
    fun `deve mostrar o mate e recusar lances depois`() {
        val viewModel = novoViewModel()

        viewModel.jogar("f2f3", "e7e5", "g2g4", "d8h4")

        viewModel.uiState.value.resultado shouldBe ResultadoPartida.XequeMate(Cor.PRETA)
        viewModel.uiState.value.emXeque shouldBe true
        viewModel.uiState.value.empatesDisponiveis
            .shouldBeEmpty()
    }

    @Test
    fun `deve abandonar pela cor escolhida e comecar de novo`() {
        val viewModel = novoViewModel()
        viewModel.jogar("e2e4")

        viewModel.processar(PartidaIntent.Abandonar(Cor.PRETA))
        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Abandono(Cor.PRETA)

        viewModel.processar(PartidaIntent.NovaPartida)
        viewModel.uiState.value.posicao shouldBe Posicao.inicial()
        viewModel.uiState.value.resultado
            .shouldBeNull()
    }

    @Test
    fun `deve oferecer e aceitar o empate por tripla repeticao`() {
        val viewModel = novoViewModel()

        viewModel.jogar("g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8")
        viewModel.uiState.value.empatesDisponiveis shouldBe setOf(Reivindicacao.REPETICAO_TRIPLA)

        viewModel.processar(PartidaIntent.PedirEmpate(Reivindicacao.REPETICAO_TRIPLA))
        viewModel.uiState.value.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.REPETICAO_TRIPLA)
    }

    @Test
    fun `deve restaurar a partida e o encerramento quando o processo e recriado`() {
        // Dado: uma partida jogada e abandonada, com o estado salvo
        val salvo = SavedStateHandle()
        val original = novoViewModel(salvo)
        original.jogar("e2e4", "e7e5")
        original.processar(PartidaIntent.CombinarEmpate)

        // Quando: o ViewModel é recriado com o mesmo SavedStateHandle
        val restaurado = novoViewModel(salvo)

        // Então (o balão é passageiro e não volta com o processo)
        restaurado.uiState.value.copy(balao = null) shouldBe original.uiState.value.copy(balao = null)
        restaurado.uiState.value.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.ACORDO)
    }

    @Nested
    inner class SalvarERetomar {
        @Test
        fun `deve gravar a partida nova e cada lance`() {
            val viewModel = novoViewModel()

            viewModel.jogar("e2e4", "c7c5")

            val gravada = requireNotNull(repositorio.gravadas.single())
            gravada.lances shouldBe listOf("e2e4", "c7c5")
            gravada.resultado.shouldBeNull()
            viewModel.uiState.value.lancesSan shouldBe listOf("e4", "c5")
        }

        @Test
        fun `deve continuar a partida em andamento com o ritmo e o giro dela`() {
            // Dado: uma partida 10+5 girando, com dois lances, gravada
            val anterior =
                novoViewModel(
                    SavedStateHandle(
                        mapOf(
                            ARGUMENTO_CONTROLE_DE_TEMPO to ControleDeTempo.DEZ_MAIS_CINCO.codigo,
                            ARGUMENTO_GIRAR to true,
                        ),
                    ),
                )
            anterior.jogar("d2d4", "d7d5")

            // Quando: "Continuar partida" abre outra tela, sem argumentos de ritmo
            val continuada = novoViewModel(SavedStateHandle(mapOf(ARGUMENTO_CONTINUAR to true)))

            // Então
            continuada.uiState.value.lancesSan shouldBe listOf("d4", "d5")
            continuada.uiState.value.tempo
                ?.brancasMs shouldBe 600_000L + 5_000
            continuada.uiState.value.girado shouldBe false
            continuada.jogar("c2c4")
            continuada.uiState.value.girado shouldBe true
        }

        @Test
        fun `deve comecar outra partida e deixar a anterior no historico`() {
            val viewModel = novoViewModel()
            viewModel.jogar("e2e4")

            viewModel.processar(PartidaIntent.NovaPartida)
            viewModel.jogar("d2d4")

            repositorio.gravadas.map { it.lances } shouldBe listOf(listOf("e2e4"), listOf("d2d4"))
            novoViewModel(SavedStateHandle(mapOf(ARGUMENTO_CONTINUAR to true))).uiState.value.lancesSan shouldBe
                listOf("d4")
        }

        @Test
        fun `deve comecar uma partida nova se nao ha nada para continuar`() {
            val viewModel = novoViewModel(SavedStateHandle(mapOf(ARGUMENTO_CONTINUAR to true)))

            viewModel.uiState.value.posicao shouldBe Posicao.inicial()
            viewModel.uiState.value.carregada shouldBe true
            repositorio.gravadas.size shouldBe 1
        }
    }

    @Nested
    inner class DoisJogadores {
        private fun comRelogio(
            controle: ControleDeTempo,
            agora: () -> Long,
            girar: Boolean = false,
        ) = novoViewModel(
            SavedStateHandle(mapOf(ARGUMENTO_CONTROLE_DE_TEMPO to controle.codigo, ARGUMENTO_GIRAR to girar)),
            agora,
        )

        @Test
        fun `deve girar o tabuleiro para quem joga so quando pedido`() {
            val girando = comRelogio(ControleDeTempo.SEM_RELOGIO, agora = { 0L }, girar = true)
            val fixo = novoViewModel()

            girando.uiState.value.girado shouldBe false
            girando.jogar("e2e4")
            fixo.jogar("e2e4")

            girando.uiState.value.girado shouldBe true
            fixo.uiState.value.girado shouldBe false
            fixo.uiState.value.tempo
                .shouldBeNull()
        }

        @Test
        fun `deve contar o tempo de quem joga e somar o incremento`() =
            runTest(principal.dispatcher) {
                // Dado: 5 min + 3 s, com a tela visível
                val viewModel = comRelogio(ControleDeTempo.CINCO_MAIS_TRES, agora = { testScheduler.currentTime })
                viewModel.processar(PartidaIntent.Retomar)

                // Quando: as brancas pensam 10 s e jogam
                advanceTimeBy(10_000)
                viewModel.jogar("e2e4")
                advanceTimeBy(2_000)
                runCurrent()

                // Então
                val tempo = requireNotNull(viewModel.uiState.value.tempo)
                tempo.brancasMs shouldBe 300_000L - 10_000 + 3_000
                tempo.pretasMs shouldBe 300_000L - 2_000
                tempo.correndo shouldBe true
                viewModel.processar(PartidaIntent.Pausar)
            }

        @Test
        fun `deve parar o relogio quando a tela sai de vista`() =
            runTest(principal.dispatcher) {
                val viewModel = comRelogio(ControleDeTempo.CINCO_MAIS_TRES, agora = { testScheduler.currentTime })
                viewModel.processar(PartidaIntent.Retomar)
                advanceTimeBy(4_000)

                viewModel.processar(PartidaIntent.Pausar)
                advanceTimeBy(60_000)

                val tempo = requireNotNull(viewModel.uiState.value.tempo)
                tempo.brancasMs shouldBe 296_000L
                tempo.correndo shouldBe false
            }

        @Test
        fun `deve encerrar a partida quando o tempo acaba`() =
            runTest(principal.dispatcher) {
                // Dado: as pretas jogam rápido e as brancas deixam o tempo acabar
                val viewModel = comRelogio(ControleDeTempo.CINCO_MAIS_TRES, agora = { testScheduler.currentTime })
                viewModel.processar(PartidaIntent.Retomar)
                viewModel.jogar("e2e4", "e7e5")

                // Quando
                advanceTimeBy(300_000 + 3_000 + 1)
                runCurrent()

                // Então: as pretas ainda têm material, logo vencem; desfazer não ressuscita o relógio
                viewModel.uiState.value.resultado shouldBe ResultadoPartida.TempoEsgotado(Cor.BRANCA)
                viewModel.uiState.value.tempo
                    ?.brancasMs shouldBe 0L
                viewModel.processar(PartidaIntent.Desfazer)
                viewModel.uiState.value.resultado shouldBe ResultadoPartida.TempoEsgotado(Cor.BRANCA)
            }

        @Test
        fun `deve guardar o tempo restante quando o processo e recriado`() =
            runTest(principal.dispatcher) {
                val salvo =
                    SavedStateHandle(mapOf(ARGUMENTO_CONTROLE_DE_TEMPO to ControleDeTempo.DEZ_MAIS_CINCO.codigo))
                val original = novoViewModel(salvo) { testScheduler.currentTime }
                original.processar(PartidaIntent.Retomar)
                advanceTimeBy(7_000)
                original.jogar("d2d4")
                original.processar(PartidaIntent.Pausar)

                val restaurado = novoViewModel(salvo) { testScheduler.currentTime }

                restaurado.uiState.value.tempo shouldBe original.uiState.value.tempo
                restaurado.uiState.value.tempo
                    ?.brancasMs shouldBe 600_000L - 7_000 + 5_000
                restaurado.uiState.value.vez shouldBe Cor.PRETA
            }
    }
}

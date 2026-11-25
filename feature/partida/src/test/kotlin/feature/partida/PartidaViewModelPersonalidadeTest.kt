package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.pedirDicaDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorSomenteTexto
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * A personalidade no fluxo do lance (passo 42), com os dublês do domínio. Critério do passo:
 * desfazer e refazer resulta exatamente no mesmo estado, inclusive no que fica gravado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelPersonalidadeTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())
    private val repositorio = RepositorioEmMemoria()
    private val analisador = AnalisadorFalso()

    /** O jogador de brancas contra o Aprendiz, que responde na hora com o primeiro lance legal. */
    private val contraIa =
        mapOf(ARGUMENTO_NIVEL_IA to 1, ARGUMENTO_COR_DO_JOGADOR to EscolhaDeCor.BRANCAS.codigo)

    private fun novoViewModel(argumentos: Map<String, Any> = contraIa): PartidaViewModel =
        PartidaViewModel(
            SavedStateHandle(argumentos),
            repositorio,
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
        ).also { it.processar(PartidaIntent.Retomar) }

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun PartidaViewModel.jogar(uci: String) {
        processar(PartidaIntent.Jogar(GeradorLegal.lances(uiState.value.posicao).single { it.uci == uci }))
    }

    private fun exercito(confianca: Int) =
        ExercitoSalvo(ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { confianca }), XpDoExercito.novo())

    private val gravada
        get() = repositorio.gravadas.last()

    /** Critério do passo 42: desfazer e refazer o mesmo lance volta exatamente ao mesmo estado. */
    @Test
    fun `deve voltar ao mesmo estado e ao mesmo exercito gravado ao desfazer e refazer`() {
        // Dado: um lance analisado, a dica do cavalo seguida e o lance analisado
        val viewModel = novoViewModel()
        viewModel.jogar("e2e4")
        viewModel.processar(PartidaIntent.SelecionarPeca(casa("g1")))
        viewModel.processar(PartidaIntent.PedirDica)
        val sugerido =
            requireNotNull(
                viewModel.uiState.value.dica
                    ?.lanceSan,
            )
        viewModel.jogar("g1h3")
        val personalidadeAntes = gravada.personalidade
        val exercitoAntes = repositorio.exercitoGuardado
        val cplAntes = viewModel.uiState.value.cplPorLance
        val analisesAntes = analisador.pedidos.size

        // Quando: desfaz o par (o lance e a resposta da IA) e refaz o mesmo lance
        viewModel.processar(PartidaIntent.Desfazer)
        val desfeita = gravada.personalidade
        viewModel.jogar("g1h3")

        // Então
        sugerido shouldBe "Ch3"
        gravada.personalidade shouldBe personalidadeAntes
        repositorio.exercitoGuardado shouldBe exercitoAntes
        viewModel.uiState.value.cplPorLance shouldBe cplAntes
        // O lance refeito não é analisado de novo: a análise dele voltou com ele
        analisador.pedidos.size shouldBe analisesAntes
        desfeita
            ?.lados
            ?.single()
            ?.registros
            ?.all { it.ply < 2 } shouldBe true
        personalidadeAntes
            ?.lados
            ?.single()
            ?.registros
            ?.any { it is Registro.DicaMostrada && it.ply == 2 } shouldBe true
    }

    @Test
    fun `deve guardar o exercito do jogador a cada lance contra a IA`() {
        val viewModel = novoViewModel()

        viewModel.jogar("e2e4")

        // O peão jogou e foi bem (CPL 0): +3 de confiança e 2 de XP de lance, além dos 5 de participar
        val guardado = repositorio.exercitoGuardado.shouldNotBeNull()
        guardado.confianca.de(requireNotNull(IdPersonagem.doCodigo("peao-e2"))) shouldBe 63
        guardado.xp.de(requireNotNull(IdPersonagem.doCodigo("peao-e2"))) shouldBe 7
        gravada.personalidade
            ?.lados
            ?.single()
            ?.cor shouldBe Cor.BRANCA
    }

    @Test
    fun `nao deve guardar exercito no modo local`() {
        val viewModel = novoViewModel(emptyMap())

        viewModel.jogar("e2e4")
        viewModel.jogar("e7e5")

        repositorio.exercitoGuardado.shouldBeNull()
        gravada.personalidade?.lados?.map { it.cor } shouldBe listOf(Cor.BRANCA, Cor.PRETA)
        viewModel.uiState.value.cplPorLance shouldBe mapOf(0 to 0, 1 to 10)
    }

    @Test
    fun `deve soltar a peca que recusou e gravar a recusa`() {
        // Dado: o exército guardado está com a confiança no chão
        repositorio.exercitoGuardado = exercito(0)
        val viewModel = novoViewModel()

        // Quando: toca as peças até uma recusar (60% de chance cada)
        val recusou =
            IdPersonagem.TODOS.firstOrNull { quem ->
                viewModel.processar(PartidaIntent.SelecionarPeca(quem.casaInicial(Cor.BRANCA)))
                val aviso = viewModel.uiState.value.aviso
                if (aviso?.recusou != true) viewModel.processar(PartidaIntent.SelecionarPeca(null))
                aviso?.recusou == true
            }

        // Então
        recusou.shouldNotBeNull()
        viewModel.uiState.value.chaveDaSelecao shouldBe 1
        // A recusa sempre fala, por cima de qualquer reclamação de antes (passo 49)
        val balao =
            viewModel.uiState.value.balao
                .shouldNotBeNull()
        balao.situacao shouldBe SituacaoDaFala.RECUSA
        balao.texto shouldBe "recusa"
        balao.casa shouldBe recusou.casaInicial(Cor.BRANCA)
        // Tocar no balão fecha a recusa (uma reclamação que esperava pode vir em seguida)
        viewModel.processar(PartidaIntent.FecharBalao)
        viewModel.uiState.value.balao
            ?.situacao shouldNotBe SituacaoDaFala.RECUSA
        gravada.personalidade
            ?.lados
            ?.single()
            ?.registros shouldBe listOf(Registro.Recusa(0, recusou))
    }

    @Test
    fun `deve ceder a peca que recusou quando o jogador insiste`() {
        // Dado: uma peça recusou
        repositorio.exercitoGuardado = exercito(0)
        val viewModel = novoViewModel()
        val recusou =
            IdPersonagem.TODOS.first { quem ->
                viewModel.processar(PartidaIntent.SelecionarPeca(quem.casaInicial(Cor.BRANCA)))
                val aviso = viewModel.uiState.value.aviso
                if (aviso?.recusou != true) viewModel.processar(PartidaIntent.SelecionarPeca(null))
                aviso?.recusou == true
            }

        // Quando: o jogador toca nela de novo até ela ceder (de 1 a 3 vezes)
        val toques =
            (1..3).first {
                viewModel.processar(PartidaIntent.SelecionarPeca(recusou.casaInicial(Cor.BRANCA)))
                viewModel.uiState.value.aviso
                    ?.cedeu == true
            }

        // Então: ela vai, reclamando, e cada insistência fica gravada
        viewModel.uiState.value.aviso
            ?.recusou shouldBe false
        viewModel.uiState.value.chaveDaSelecao shouldBe toques
        gravada.personalidade
            ?.lados
            ?.single()
            ?.registros shouldBe listOf(Registro.Recusa(0, recusou)) + List(toques) { Registro.Insistencia(0, recusou) }
    }

    @Test
    fun `deve retomar a partida com a mesma personalidade`() {
        val viewModel = novoViewModel()
        viewModel.jogar("e2e4")
        viewModel.jogar("d2d4")
        val antes = gravada.personalidade

        val retomada = novoViewModel(contraIa + (ARGUMENTO_CONTINUAR to true))

        retomada.uiState.value.cplPorLance shouldBe viewModel.uiState.value.cplPorLance
        gravada.personalidade shouldBe antes
    }

    @Test
    fun `deve mostrar a moral, os rostos e o painel da peca tocada`() {
        // Dado: o exército guardado com o cavalo de g1 desconfiado e o resto confiante
        val cavalo = requireNotNull(IdPersonagem.doCodigo("cavalo-g1"))
        repositorio.exercitoGuardado =
            ExercitoSalvo(
                ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 80 } + (cavalo to 20)),
                XpDoExercito(IdPersonagem.TODOS.associateWith { 0 } + (cavalo to 140)),
            )
        val viewModel = novoViewModel()
        val antes = viewModel.uiState.value.personalidade

        // Quando
        viewModel.processar(PartidaIntent.SelecionarPeca(casa("g1")))

        // Então: a moral é das 16 vivas, só as brancas (do jogador) têm rosto da personalidade
        // (37 × 80 + 3 × 20) / 40 = 75,5 (o cavalo pesa 3)
        antes.moral shouldBe 76
        antes.rostos.keys.all { it.fileira <= 1 } shouldBe true
        antes.rostos.size shouldBe 16
        antes.painel.shouldBeNull()
        val painel =
            viewModel.uiState.value.personalidade.painel
                .shouldNotBeNull()
        painel.nome shouldBe "Galopante"
        painel.codigo shouldBe "cavalo-g1"
        painel.sotaque shouldBe "Gaúcho"
        // ce = 0,8 × 20 + 0,2 × 75,5 = 31,1: desconfiado, nível 2 (140 XP), rumo aos 300
        painel.confianca shouldBe 31
        painel.humor shouldBe Humor.DESCONFIADO
        painel.nivel shouldBe 2
        painel.xpDoProximo shouldBe 300
        viewModel.uiState.value.personalidade.rostos[casa("g1")] shouldBe painel.rosto
    }

    /** Critério do passo 44: o resumo bate com o exército que a partida grava. */
    @Test
    fun `deve mostrar o resumo so no fim e batendo com o exercito gravado`() {
        // Dado: o bispo de f1 a 5 XP do nível 2
        val bispo = requireNotNull(IdPersonagem.doCodigo("bispo-f1"))
        repositorio.exercitoGuardado =
            ExercitoSalvo(
                ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 60 }),
                XpDoExercito(IdPersonagem.TODOS.associateWith { 0 } + (bispo to 95)),
            )
        val viewModel = novoViewModel()
        viewModel.jogar("e2e4")
        viewModel.uiState.value.resumo shouldBe emptyList()

        // Quando
        viewModel.processar(PartidaIntent.Abandonar(Cor.BRANCA))

        // Então: o XP do resumo é o gravado; a confiança é a do fim, antes da regressão
        val resumo =
            viewModel.uiState.value.resumo
                .single()
        resumo.cor shouldBe Cor.BRANCA
        resumo.pecas.size shouldBe 16
        resumo.moralAntes shouldBe 60
        resumo.pecas.first().nome shouldBe "Sir Diagonal"
        resumo.pecas.first().subiu shouldBe true
        resumo.quemFala shouldBe "Sir Diagonal"
        // A fala sai do banco (passo 48), pela situação e com o nível novo
        resumo.fala shouldBe "subiu_nivel nivel=2"
        val guardado = repositorio.exercitoGuardado.shouldNotBeNull()
        resumo.pecas.sumOf { it.xpGanho } shouldBe guardado.xp.valores.values
            .sum() - 95
    }
}

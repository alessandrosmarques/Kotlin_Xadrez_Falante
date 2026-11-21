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
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * `PartidaViewModel` no modo contra a IA (passo 33), com o [AdversarioFalso] (joga o primeiro
 * lance legal). O dispatcher imediato faz o computador responder dentro da própria intenção, a
 * não ser que o teste segure a resposta para ver o estado "pensando".
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelContraIaTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val repositorio = RepositorioEmMemoria()
    private val adversario = AdversarioFalso()
    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())

    /** Partida contra o nível [nivel], com o jogador de [cor], já na tela (relógio e IA liberados). */
    private fun contraIa(
        nivel: Int = 1,
        cor: EscolhaDeCor = EscolhaDeCor.BRANCAS,
        visivel: Boolean = true,
        salvo: SavedStateHandle =
            SavedStateHandle(mapOf(ARGUMENTO_NIVEL_IA to nivel, ARGUMENTO_COR_DO_JOGADOR to cor.codigo)),
    ): PartidaViewModel =
        PartidaViewModel(
            salvo,
            repositorio,
            RelogioMonotonico { 0L },
            adversario,
            balanceamento,
            AnalisadorFalso(),
            pedirDicaDeTeste(),
            requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
            FalasDeTeste(),
            ReprodutorSomenteTexto,
            ConfiguracoesEmMemoria(Configuracoes(guiaVisto = true)),
            ExercitoEmMemoria(),
        ).also {
            if (visivel) it.processar(PartidaIntent.Retomar)
        }

    private fun PartidaViewModel.jogar(uci: String) {
        val lance = GeradorLegal.lances(uiState.value.posicao).single { it.uci == uci }
        processar(PartidaIntent.Jogar(lance))
    }

    @Test
    fun `deve responder com o lance da IA depois do lance do jogador`() {
        // Dado
        val viewModel = contraIa()

        // Quando
        viewModel.jogar("e2e4")

        // Então: o computador (pretas) já jogou, e é a vez do jogador de novo
        val estado = viewModel.uiState.value
        estado.meiosLances shouldBe 2
        estado.vez shouldBe Cor.BRANCA
        estado.pensando shouldBe false
        estado.corDaIa shouldBe Cor.PRETA
    }

    @Test
    fun `deve abrir pensando quando o computador tem as brancas e mostrar as pretas embaixo`() {
        val viewModel = contraIa(cor = EscolhaDeCor.PRETAS)

        val estado = viewModel.uiState.value
        estado.meiosLances shouldBe 1
        estado.vez shouldBe Cor.PRETA
        estado.girado shouldBe true
    }

    @Test
    fun `deve passar ao adversario o nivel do balanceamento`() {
        val viewModel = contraIa(nivel = 3)

        viewModel.jogar("e2e4")

        adversario.ultimoNivel?.id shouldBe "adepto"
        viewModel.uiState.value.nivelIaId shouldBe "adepto"
    }

    @Test
    fun `nao deve pensar com a tela fora de vista e deve pensar ao voltar`() {
        // Dado: o computador tem as brancas, mas a tela ainda não está visível
        val viewModel = contraIa(cor = EscolhaDeCor.PRETAS, visivel = false)
        adversario.pedidos shouldBe 0

        // Quando
        viewModel.processar(PartidaIntent.Retomar)

        // Então
        viewModel.uiState.value.meiosLances shouldBe 1
    }

    @Test
    fun `deve mostrar pensando e travar o tabuleiro na vez do computador`() {
        // Dado: o computador demora para responder
        val viewModel = contraIa()
        adversario.segurar = true

        // Quando: o jogador joga, e tenta jogar de novo pelas pretas
        viewModel.jogar("e2e4")
        val pensando = viewModel.uiState.value
        viewModel.jogar("e7e5")

        // Então: o lance pelas pretas é ignorado, e a resposta chega quando o motor responde
        pensando.pensando shouldBe true
        pensando.tabuleiroLiberado shouldBe false
        viewModel.uiState.value.meiosLances shouldBe 1
        adversario.soltar()
        viewModel.uiState.value.meiosLances shouldBe 2
        viewModel.uiState.value.pensando shouldBe false
        viewModel.uiState.value.tabuleiroLiberado shouldBe true
    }

    @Test
    fun `deve desfazer o par de lances ate a vez do jogador`() {
        val viewModel = contraIa()
        viewModel.jogar("e2e4")

        viewModel.processar(PartidaIntent.Desfazer)

        val estado = viewModel.uiState.value
        estado.meiosLances shouldBe 0
        estado.vez shouldBe Cor.BRANCA
        estado.podeDesfazer shouldBe false
    }

    @Test
    fun `nao deve oferecer desfazer quando so o computador jogou`() {
        val viewModel = contraIa(cor = EscolhaDeCor.PRETAS)

        viewModel.uiState.value.podeDesfazer shouldBe false
    }

    @Test
    fun `deve cancelar o pensamento ao desfazer e ignorar a resposta atrasada`() {
        // Dado: o computador está pensando na resposta a e4
        val viewModel = contraIa()
        adversario.segurar = true
        viewModel.jogar("e2e4")

        // Quando
        viewModel.processar(PartidaIntent.Desfazer)
        adversario.soltar()

        // Então: volta à posição inicial, sem lance do computador
        viewModel.uiState.value.meiosLances shouldBe 0
        viewModel.uiState.value.pensando shouldBe false
    }

    @Test
    fun `deve oferecer tentar de novo quando o motor falha`() {
        // Dado
        val viewModel = contraIa()
        adversario.proximaFalha = FalhaDoMotor.NaoRespondeu

        // Quando
        viewModel.jogar("e2e4")
        val comFalha = viewModel.uiState.value
        viewModel.processar(PartidaIntent.TentarDeNovo)

        // Então: a partida não se perde, e o computador joga na segunda tentativa
        comFalha.falhaIa shouldBe true
        comFalha.meiosLances shouldBe 1
        viewModel.uiState.value.falhaIa shouldBe false
        viewModel.uiState.value.meiosLances shouldBe 2
    }

    @Test
    fun `deve aceitar so a desistencia do jogador e recusar empate combinado`() {
        val viewModel = contraIa()

        viewModel.processar(PartidaIntent.Abandonar(Cor.PRETA))
        viewModel.processar(PartidaIntent.CombinarEmpate)
        viewModel.uiState.value.resultado
            .shouldBeNull()

        viewModel.processar(PartidaIntent.Abandonar(Cor.BRANCA))
        viewModel.uiState.value.resultado
            .shouldBeInstanceOf<ResultadoPartida.Abandono>()
    }

    @Test
    fun `deve gravar o adversario e retomar a partida contra a IA`() {
        // Dado: uma partida contra o Adepto, jogando de pretas
        contraIa(nivel = 3, cor = EscolhaDeCor.PRETAS).jogar("e7e5")
        repositorio.gravadas.single().modo shouldBe ModoDePartida.ContraIa(3, Cor.BRANCA)

        // Quando: "Continuar partida" no menu
        val retomada = contraIa(salvo = SavedStateHandle(mapOf(ARGUMENTO_CONTINUAR to true)))

        // Então: o mesmo adversário, e é a vez do jogador
        val estado = retomada.uiState.value
        estado.corDaIa shouldBe Cor.BRANCA
        estado.nivelIaId shouldBe "adepto"
        estado.meiosLances shouldBe 3
        estado.vez shouldBe Cor.PRETA
    }

    @Test
    fun `deve manter o adversario na nova partida`() {
        val viewModel = contraIa(nivel = 7)
        viewModel.jogar("e2e4")

        viewModel.processar(PartidaIntent.NovaPartida)

        viewModel.uiState.value.nivelIaId shouldBe "arquimago"
        viewModel.uiState.value.meiosLances shouldBe 0
    }
}

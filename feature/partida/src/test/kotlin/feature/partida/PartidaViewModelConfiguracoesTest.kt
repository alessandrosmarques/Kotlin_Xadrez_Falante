package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.ConfiguracoesEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.pedirDicaDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.ExercitoEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorFalso
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/** Um reprodutor que sempre consegue tocar, para ver o "Áudio das falas" decidir. */
private class ReprodutorQueToca : ReprodutorDeFala {
    override fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean = true

    override fun parar() = Unit
}

/** As configurações na partida (passo 55): recusas, balões, frequência e áudio das falas e animações. */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelConfiguracoesTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull())
    private val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())
    private val repositorio =
        RepositorioEmMemoria().apply {
            // Um exército sem confiança nenhuma: com as recusas ligadas, as peças recusam
            exercitoGuardado =
                ExercitoSalvo(ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 0 }), XpDoExercito.novo())
        }

    private fun novoViewModel(
        config: Configuracoes,
        reprodutor: ReprodutorDeFala = ReprodutorQueToca(),
    ): PartidaViewModel =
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
            reprodutor,
            ConfiguracoesEmMemoria(config.copy(guiaVisto = true)),
            ExercitoEmMemoria(),
        ).also { it.processar(PartidaIntent.Retomar) }

    /** Toca as peças uma a uma e devolve se alguma recusou e se alguma reclamou. */
    private fun PartidaViewModel.tocarTodas(): Pair<Boolean, Boolean> {
        var recusou = false
        var reclamou = false
        IdPersonagem.TODOS.forEach { quem ->
            processar(PartidaIntent.SelecionarPeca(quem.casaInicial(Cor.BRANCA)))
            uiState.value.aviso?.let { if (it.recusou) recusou = true else reclamou = true }
            processar(PartidaIntent.SelecionarPeca(null))
        }
        return recusou to reclamou
    }

    @Test
    fun `nao deve recusar com as recusas desligadas, so reclamar`() {
        val (recusou, reclamou) = novoViewModel(Configuracoes(recusasLigadas = false)).tocarTodas()
        val (recusouLigadas, _) = novoViewModel(Configuracoes()).tocarTodas()

        recusou shouldBe false
        reclamou shouldBe true
        recusouLigadas shouldBe true
    }

    @Test
    fun `deve calar a reclamacao com pouca fala e mostrar com a normal`() {
        val pouca = novoViewModel(Configuracoes(recusasLigadas = false, frequenciaDeFalas = FrequenciaDeFalas.POUCA))
        val normal = novoViewModel(Configuracoes(recusasLigadas = false))

        pouca.processar(PartidaIntent.SelecionarPeca(IdPersonagem.TODOS.first().casaInicial(Cor.BRANCA)))
        normal.processar(PartidaIntent.SelecionarPeca(IdPersonagem.TODOS.first().casaInicial(Cor.BRANCA)))

        pouca.uiState.value.balao shouldBe null
        normal.uiState.value.balao
            ?.situacao shouldBe SituacaoDaFala.RECLAMACAO
    }

    @Test
    fun `deve calar as pecas com os baloes desligados e manter o aviso da recusa`() {
        val semBaloes = novoViewModel(Configuracoes(baloesDeFala = false))
        val comBaloes = novoViewModel(Configuracoes())

        val recusouSemBalao = semBaloes.tocarAteRecusar()
        val recusouComBalao = comBaloes.tocarAteRecusar()

        recusouSemBalao shouldBe true
        semBaloes.uiState.value.balao shouldBe null
        recusouComBalao shouldBe true
        comBaloes.uiState.value.balao
            ?.situacao shouldBe SituacaoDaFala.RECUSA
    }

    /** Toca as peças uma a uma até uma recusar; devolve se alguma recusou. */
    private fun PartidaViewModel.tocarAteRecusar(): Boolean =
        IdPersonagem.TODOS.any { id ->
            processar(PartidaIntent.SelecionarPeca(id.casaInicial(Cor.BRANCA)))
            uiState.value.aviso?.recusou == true
        }

    @Test
    fun `deve tocar o audio so com o audio das falas ligado e reduzir as animacoes`() {
        val semAudio = novoViewModel(Configuracoes(recusasLigadas = false))
        val comAudio =
            novoViewModel(Configuracoes(recusasLigadas = false, audioDasFalas = true, reduzirAnimacoes = true))

        val casa = IdPersonagem.TODOS.first().casaInicial(Cor.BRANCA)
        semAudio.processar(PartidaIntent.SelecionarPeca(casa))
        comAudio.processar(PartidaIntent.SelecionarPeca(casa))

        semAudio.uiState.value.balao
            ?.comAudio shouldBe false
        comAudio.uiState.value.balao
            ?.comAudio shouldBe true
        semAudio.uiState.value.animacoesReduzidas shouldBe false
        comAudio.uiState.value.animacoesReduzidas shouldBe true
    }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalasDeTeste
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorSomenteTexto
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

/** Um reprodutor em que toda fala [comAudio] tem som; guarda o que tocou. */
private class ReprodutorDeTeste(private val comAudio: Boolean) : ReprodutorDeFala {
    val tocadas = mutableListOf<String>()

    override fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        if (comAudio) tocadas += id
        return comAudio
    }

    override fun parar() = Unit

    override fun temAudio(
        id: String,
        quem: IdPersonagem,
    ): Boolean = comAudio
}

/**
 * Os balões da partida: o comentário do lance calmo (02/12/2026), só numa parte dos lances pela
 * chance do balanceamento, e os balões independentes do áudio (03/12/2026).
 */
class BaloesDaPartidaTest {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @AfterEach
    fun fechar() = escopo.cancel()

    private fun baloes(
        chance: Double,
        reprodutor: ReprodutorDeFala = ReprodutorSomenteTexto,
    ) = BaloesDaPartida(
        FalasDeTeste(),
        reprodutor,
        escopo,
        comPersonalidade = { true },
        chanceDeComentarOLance = chance,
    ) {}

    /** O peão de a2 anda uma casa: lance calmo, sem captura nem xeque. */
    private fun lanceCalmo(): Pair<EstadoPartida, EstadoPartida> {
        val antes = EstadoPartida.doHistorico(semente = 7L)
        val lance = GeradorLegal.lances(Posicao.inicial()).single { it.uci == "a2a3" }
        return antes to EstadoPartida.doHistorico(lances = listOf(lance), semente = 7L)
    }

    @Test
    fun `com chance 1 a peca comenta o lance calmo`() {
        val baloes = baloes(chance = 1.0)
        val (antes, depois) = lanceCalmo()

        baloes.aoLance(antes, depois)

        baloes.atual?.situacao shouldBe SituacaoDaFala.LANCE
    }

    @Test
    fun `com chance 0 o lance calmo fica quieto`() {
        val baloes = baloes(chance = 0.0)
        val (antes, depois) = lanceCalmo()

        baloes.aoLance(antes, depois)

        baloes.atual shouldBe null
    }

    /** O lance calmo, comentado sempre (chance 1), com as configurações de balão e áudio dadas. */
    private fun comentar(
        balaoLigado: Boolean,
        audioLigado: Boolean,
        reprodutor: ReprodutorDeTeste,
    ): BaloesDaPartida {
        val baloes = baloes(chance = 1.0, reprodutor = reprodutor)
        baloes.ligados = balaoLigado
        baloes.audioLigado = audioLigado
        val (antes, depois) = lanceCalmo()
        baloes.aoLance(antes, depois)
        return baloes
    }

    @Test
    fun `balao e audio ligados - mostra o balao e toca a voz`() {
        val reprodutor = ReprodutorDeTeste(comAudio = true)

        val baloes = comentar(balaoLigado = true, audioLigado = true, reprodutor)

        baloes.atual?.comAudio shouldBe true
        reprodutor.tocadas shouldBe listOf("teste.lance.001")
    }

    @Test
    fun `so o balao ligado - mostra o balao, sem voz`() {
        val reprodutor = ReprodutorDeTeste(comAudio = true)

        val baloes = comentar(balaoLigado = true, audioLigado = false, reprodutor)

        baloes.atual?.comAudio shouldBe false
        reprodutor.tocadas shouldBe emptyList()
    }

    @Test
    fun `so o audio ligado - a peca fala em voz, sem balao na tela`() {
        val reprodutor = ReprodutorDeTeste(comAudio = true)

        val baloes = comentar(balaoLigado = false, audioLigado = true, reprodutor)

        baloes.atual shouldBe null
        reprodutor.tocadas shouldBe listOf("teste.lance.001")
    }

    @Test
    fun `so o audio ligado e a fala sem voz - fica quieta`() {
        val reprodutor = ReprodutorDeTeste(comAudio = false)

        val baloes = comentar(balaoLigado = false, audioLigado = true, reprodutor)

        baloes.atual shouldBe null
        reprodutor.tocadas shouldBe emptyList()
    }

    @Test
    fun `balao e audio desligados - fica quieta`() {
        val reprodutor = ReprodutorDeTeste(comAudio = true)

        val baloes = comentar(balaoLigado = false, audioLigado = false, reprodutor)

        baloes.atual shouldBe null
        reprodutor.tocadas shouldBe emptyList()
    }
}

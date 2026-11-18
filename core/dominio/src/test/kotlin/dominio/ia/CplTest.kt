package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Mate em centipeões (doc 07 §5); o motor converte o `score mate` neste valor. */
private const val MATE = 10_000

/** A perda em centipeões (CPL) e a profundidade da análise ajustada ao aparelho (passo 34). */
class CplTest {
    private val configuracao =
        ConfiguracaoCpl(profundidadeInicial = 10, profundidadeMinima = 6, profundidadeMaxima = 14, tempoAlvoMs = 600)

    private fun avaliacao(
        melhor: Int,
        jogado: Int,
    ) = AvaliacaoDeLance(melhor, jogado, melhorLance = null, profundidade = 10, duracaoMs = 0)

    @Test
    fun `deve medir a perda do lance jogado em relacao ao melhor`() {
        avaliacao(melhor = 35, jogado = -120).cpl shouldBe 155
    }

    @Test
    fun `deve dar zero quando o lance jogado e o melhor`() {
        avaliacao(melhor = 35, jogado = 35).cpl shouldBe 0
    }

    @Test
    fun `nunca deve dar perda negativa quando a busca do lance jogado avalia melhor`() {
        // Ruído das duas buscas: o lance jogado não ganha do melhor
        avaliacao(melhor = 20, jogado = 31).cpl shouldBe 0
    }

    @Test
    fun `deve contar mate perdido como a diferenca para mais ou menos dez mil`() {
        // Tinha mate e jogou um lance que deixa a partida igual
        avaliacao(melhor = MATE, jogado = 0).cpl shouldBe 10_000
        // Entregou mate ao adversário numa posição igual
        avaliacao(melhor = 0, jogado = -MATE).cpl shouldBe 10_000
    }

    @Test
    fun `deve comecar na profundidade inicial`() {
        ProfundidadeAdaptativa(configuracao).atual shouldBe 10
    }

    @Test
    fun `deve baixar a profundidade quando a analise passa do tempo-alvo`() {
        val profundidade = ProfundidadeAdaptativa(configuracao)

        profundidade.registrar(900)

        profundidade.atual shouldBe 9
    }

    @Test
    fun `deve subir a profundidade quando a analise leva menos da metade do alvo`() {
        val profundidade = ProfundidadeAdaptativa(configuracao)

        profundidade.registrar(200)

        profundidade.atual shouldBe 11
    }

    @Test
    fun `deve manter a profundidade entre a metade do alvo e o alvo`() {
        val profundidade = ProfundidadeAdaptativa(configuracao)

        profundidade.registrar(400)
        profundidade.registrar(500)

        profundidade.atual shouldBe 10
    }

    @Test
    fun `deve usar a media das ultimas analises e nao uma so`() {
        // Dado: duas análises rápidas na profundidade 11 (depois de subir uma vez)
        val profundidade = ProfundidadeAdaptativa(configuracao)
        profundidade.registrar(100)
        profundidade.registrar(350)
        profundidade.registrar(350)

        // Quando: uma análise lenta isolada, que não leva a média para cima do alvo
        profundidade.registrar(900)

        // Então: média (350 + 350 + 900) / 3 = 533 ms, dentro da faixa
        profundidade.atual shouldBe 11
    }

    @Test
    fun `nao deve passar dos limites`() {
        val lento = ProfundidadeAdaptativa(configuracao)
        val rapido = ProfundidadeAdaptativa(configuracao)

        repeat(20) {
            lento.registrar(5_000)
            rapido.registrar(1)
        }

        lento.atual shouldBe 6
        rapido.atual shouldBe 14
    }

    @Test
    fun `deve recusar configuracao fora de ordem`() {
        assertThrows<IllegalArgumentException> { configuracao.copy(profundidadeInicial = 5) }
        assertThrows<IllegalArgumentException> { configuracao.copy(tempoAlvoMs = 0) }
    }
}

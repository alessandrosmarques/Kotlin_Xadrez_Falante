package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource

/**
 * Suíte perft do doc 09 (casos obrigatórios) com os totais da wiki Chess Programming
 * ("Perft Results"). Se um total divergir, a mensagem traz o divide: compare com
 * `python ferramentas\perft-divide.py "<FEN>" <profundidade>` (oráculo `xadrez.py`).
 */
class PerftTest {
    @ParameterizedTest(name = "{0}, profundidade {2}")
    @MethodSource("casos")
    fun `deve bater com os totais de referencia`(
        nome: String,
        fen: String,
        profundidade: Int,
        esperado: Long,
    ) {
        // Dado
        val posicao = posicaoDe(fen)

        // Quando
        val obtido = Perft.contar(posicao, profundidade)

        // Então
        val pista =
            if (obtido == esperado) {
                nome
            } else {
                "$nome: divide em $fen, profundidade $profundidade:\n" +
                    Perft.dividir(posicao, profundidade).entries.joinToString("\n") { (lance, nos) -> "$lance: $nos" }
            }
        withClue(pista) { obtido shouldBe esperado }
    }

    @Test
    fun `deve somar no divide o mesmo total do perft`() {
        // Dado
        val posicao = posicaoDe(PosicoesConhecidas.KIWIPETE)

        // Quando
        val divide = Perft.dividir(posicao, 2)

        // Então: um item por lance legal e a soma igual ao perft 2
        divide.size shouldBe 48
        divide.values.sum() shouldBe 2039L
        divide["e1g1"] shouldBe 43L
    }

    @Test
    fun `deve contar uma posicao na profundidade zero`() {
        Perft.contar(Posicao.inicial(), 0) shouldBe 1L
    }

    @Test
    fun `deve recusar profundidade invalida`() {
        shouldThrow<IllegalArgumentException> { Perft.contar(Posicao.inicial(), -1) }
        shouldThrow<IllegalArgumentException> { Perft.dividir(Posicao.inicial(), 0) }
    }

    companion object {
        /** Posição 4 espelhada: deve dar os mesmos totais da original. */
        private const val PERFT_4_ESPELHADA = "r2q1rk1/pP1p2pp/Q4n2/bbp1p3/Np6/1B3NBn/pPPP1PPP/R3K2R b KQ - 0 1"

        private val TOTAIS: List<Triple<String, String, List<Long>>> =
            listOf(
                Triple("inicial", PosicoesConhecidas.INICIAL, listOf(20, 400, 8_902, 197_281, 4_865_609)),
                Triple("kiwipete", PosicoesConhecidas.KIWIPETE, listOf(48, 2_039, 97_862, 4_085_603)),
                Triple("posição 3", PosicoesConhecidas.PERFT_3, listOf(14, 191, 2_812, 43_238, 674_624)),
                Triple("posição 4", PosicoesConhecidas.PERFT_4, listOf(6, 264, 9_467, 422_333)),
                Triple("posição 4 espelhada", PERFT_4_ESPELHADA, listOf(6, 264, 9_467, 422_333)),
                Triple("posição 5", PosicoesConhecidas.PERFT_5, listOf(44, 1_486, 62_379, 2_103_487)),
                Triple("posição 6", PosicoesConhecidas.PERFT_6, listOf(46, 2_079, 89_890, 3_894_594)),
            ).map { (nome, fen, totais) -> Triple(nome, fen, totais.map { it.toLong() }) }

        /** Um caso por profundidade, para que o relatório mostre exatamente qual falhou. */
        @JvmStatic
        fun casos(): List<Arguments> =
            TOTAIS.flatMap { (nome, fen, totais) ->
                totais.mapIndexed { i, total -> Arguments.of(nome, fen, i + 1, total) }
            }
    }
}

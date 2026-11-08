package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PecaTest {
    @Test
    fun `deve trocar a cor com oposta`() {
        Cor.BRANCA.oposta shouldBe Cor.PRETA
        Cor.PRETA.oposta shouldBe Cor.BRANCA
    }

    @Test
    fun `deve usar maiuscula para brancas e minuscula para pretas no FEN`() {
        Peca(Cor.BRANCA, TipoPeca.CAVALO).simboloFen shouldBe 'N'
        Peca(Cor.PRETA, TipoPeca.DAMA).simboloFen shouldBe 'q'
        Peca(Cor.BRANCA, TipoPeca.REI).toString() shouldBe "K"
    }

    @Test
    fun `deve ler as doze letras de peca do FEN`() {
        "KQRBNPkqrbnp".forEach { letra ->
            Peca.daLetraFen(letra)?.simboloFen shouldBe letra
        }
    }

    @Test
    fun `deve devolver null para letra que nao e peca`() {
        Peca.daLetraFen('x').shouldBeNull()
        Peca.daLetraFen('1').shouldBeNull()
        TipoPeca.daLetraFen('/').shouldBeNull()
    }

    @Test
    fun `deve permitir promocao so a dama torre bispo e cavalo`() {
        // FIDE 3.7.5.1: nem rei nem peão
        TipoPeca.entries.filter { it.promovivel } shouldBe
            listOf(TipoPeca.CAVALO, TipoPeca.BISPO, TipoPeca.TORRE, TipoPeca.DAMA)
    }
}

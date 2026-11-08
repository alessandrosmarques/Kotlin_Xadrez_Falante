package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CasaTest {
    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome))

    @Test
    fun `deve calcular coluna fileira e nome a partir do indice 0x88`() {
        // Dado: e4 = fileira 3 × 16 + coluna 4
        val casa = Casa(0x34)

        // Então
        casa.coluna shouldBe 4
        casa.fileira shouldBe 3
        casa.nome shouldBe "e4"
    }

    @Test
    fun `deve ir e voltar entre nome e casa nas 64 casas`() {
        Casa.TODAS shouldHaveSize 64
        Casa.TODAS.forEach { casa -> Casa.doNome(casa.nome) shouldBe casa }
    }

    @Test
    fun `deve listar as casas de a1 a h8 fileira por fileira`() {
        Casa.TODAS.first().nome shouldBe "a1"
        Casa.TODAS[8].nome shouldBe "a2"
        Casa.TODAS.last().nome shouldBe "h8"
    }

    @Test
    fun `deve devolver null para nome que nao e casa`() {
        listOf("", "e", "e9", "i1", "e0", "E4", "e44", "4e").forEach { Casa.doNome(it).shouldBeNull() }
    }

    @Test
    fun `deve recusar indice de casa fantasma ou fora do vetor`() {
        // 0x08 é a coluna fantasma logo à direita de h1; 128 e 256 estão fora do vetor
        listOf(0x08, 0x0F, -1, 128, 256).forEach { indice ->
            shouldThrow<IllegalArgumentException> { Casa(indice) }
        }
    }

    @Test
    fun `deve recusar coluna ou fileira fora de 0 a 7`() {
        shouldThrow<IllegalArgumentException> { Casa.de(8, 0) }
        shouldThrow<IllegalArgumentException> { Casa.de(0, -1) }
    }

    @Test
    fun `deve deslocar dentro do tabuleiro`() {
        // Dado
        val e4 = casa("e4")

        // Então: +16 sobe uma fileira, -1 vai uma coluna à esquerda, +33 é o salto de cavalo f6
        e4.deslocar(16)?.nome shouldBe "e5"
        e4.deslocar(-1)?.nome shouldBe "d4"
        e4.deslocar(33)?.nome shouldBe "f6"
    }

    @Test
    fun `deve devolver null quando o deslocamento sai pela lateral ou pelas pontas`() {
        // Dado: h1 à direita cai na casa fantasma 0x08; a1 para baixo dá índice negativo
        val h1 = casa("h1")
        val a1 = casa("a1")
        val h8 = casa("h8")

        // Então
        h1.deslocar(1).shouldBeNull()
        a1.deslocar(-1).shouldBeNull()
        a1.deslocar(-16).shouldBeNull()
        h8.deslocar(16).shouldBeNull()
    }

    @Test
    fun `deve mostrar o nome no toString`() {
        Casa.de(0, 7).toString() shouldBe "a8"
    }
}

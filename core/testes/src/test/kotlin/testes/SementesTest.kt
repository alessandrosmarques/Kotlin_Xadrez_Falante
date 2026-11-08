package io.github.alessandrosmarques.xadrezbruxo.testes

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SementesTest {
    @Test
    fun `deve repetir a mesma sequencia com a mesma semente`() {
        // Dado
        val primeiro = Sementes.aleatorio()
        val segundo = Sementes.aleatorio()

        // Quando
        val sorteiosA = List(10) { primeiro.nextInt(100) }
        val sorteiosB = List(10) { segundo.nextInt(100) }

        // Então
        sorteiosA shouldBe sorteiosB
    }

    @Test
    fun `deve gerar varias sementes distintas e sempre as mesmas`() {
        // Quando
        val sementes = Sementes.varias(5)

        // Então
        sementes shouldHaveSize 5
        sementes.toSet() shouldHaveSize 5
        sementes shouldBe Sementes.varias(5)
    }
}

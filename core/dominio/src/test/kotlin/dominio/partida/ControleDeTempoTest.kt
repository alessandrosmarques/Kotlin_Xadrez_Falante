package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** O código do controle de tempo é gravado no banco: não pode mudar nem depender do nome da constante. */
class ControleDeTempoTest {
    @Test
    fun `deve manter os codigos gravados no banco`() {
        // Mudar esta lista exige migração do banco (core/dados, Migracoes.kt)
        ControleDeTempo.entries.map { it.codigo } shouldContainExactly listOf("-", "300+3", "600+5", "900+10")
    }

    @Test
    fun `deve usar o formato TimeControl do PGN`() {
        ControleDeTempo.entries.filter { it.temRelogio }.forEach { controle ->
            controle.codigo shouldBe "${controle.inicialMs / 1_000}+${controle.incrementoSegundos}"
        }
    }

    @Test
    fun `deve voltar de cada codigo para o mesmo controle`() {
        ControleDeTempo.entries.forEach { ControleDeTempo.doCodigo(it.codigo) shouldBe it }
        ControleDeTempo.doCodigo(null) shouldBe ControleDeTempo.SEM_RELOGIO
        // Um nome de constante não é código
        ControleDeTempo.doCodigo("DEZ_MAIS_CINCO") shouldBe ControleDeTempo.SEM_RELOGIO
    }
}

package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.geometry.Offset
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class MovimentoTest {
    @Test
    fun `deve deslizar em linha reta da origem ao destino`() {
        val origem = Offset(0f, 100f)
        val destino = Offset(200f, 0f)

        baseNoDeslize(origem, destino, 0f) shouldBe origem
        baseNoDeslize(origem, destino, 1f) shouldBe destino
        baseNoDeslize(origem, destino, 0.5f) shouldBe Offset(100f, 50f)
    }

    @Test
    fun `deve dar o pulinho subindo e descendo uma vez`() {
        // Casa de 100 px: o pico é 12 px no meio, e começa e termina no chão
        alturaDoSalto(0f, 100f) shouldBe (0f plusOrMinus 0.01f)
        alturaDoSalto(0.5f, 100f) shouldBe (12f plusOrMinus 0.01f)
        alturaDoSalto(1f, 100f) shouldBe (0f plusOrMinus 0.01f)
    }

    @Test
    fun `deve derrubar e apagar a peca capturada ao longo do lance`() {
        val inicio = quedaDaCapturada(0f, 100f)
        val fim = quedaDaCapturada(1f, 100f)

        inicio shouldBe Queda(descida = 0f, inclinacao = 0f, opacidade = 1f)
        fim.descida shouldBe (30f plusOrMinus 0.01f)
        fim.inclinacao shouldBe (24f plusOrMinus 0.01f)
        fim.opacidade shouldBe (0f plusOrMinus 0.01f)
    }

    @Test
    fun `deve manter as animacoes curtas`() {
        // Passo 22: no máximo 250 ms para não atrasar o jogo
        DURACAO_LANCE_MS shouldBeLessThanOrEqual 250
        DURACAO_SALTO_MS shouldBeLessThanOrEqual 250
    }
}

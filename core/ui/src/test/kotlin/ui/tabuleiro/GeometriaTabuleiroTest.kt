package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.geometry.Offset
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GeometriaTabuleiroTest {
    // 1080 px de largura, como o wireframe: a casa deve dar 118 px e o tabuleiro começar em x = 68
    private val wireframe = GeometriaTabuleiro(1080f)

    @Test
    fun `deve reproduzir as medidas do wireframe`() {
        wireframe.casa shouldBe (118f plusOrMinus 0.01f)
        wireframe.origem.x shouldBe (68f plusOrMinus 0.01f)
    }

    @Test
    fun `deve por a1 embaixo a esquerda e h8 em cima a direita`() {
        val a1 = wireframe.cantoDaCasa(0, 0)
        val h8 = wireframe.cantoDaCasa(7, 7)

        a1.x shouldBe (68f plusOrMinus 0.01f)
        a1.y shouldBe (wireframe.origem.y + 7 * wireframe.casa plusOrMinus 0.01f)
        h8.x shouldBe (68f + 7 * 118f plusOrMinus 0.05f)
        h8.y shouldBe (wireframe.origem.y plusOrMinus 0.01f)
    }

    @Test
    fun `deve apoiar a peca perto da borda de baixo da casa`() {
        val base = wireframe.baseDaPeca(4, 0)

        base.x shouldBe (68f + 4.5f * 118f plusOrMinus 0.05f)
        base.y shouldBe (wireframe.origem.y + 7.9f * 118f plusOrMinus 0.05f)
    }

    @Test
    fun `deve trocar os lados quando girado`() {
        val girado = GeometriaTabuleiro(1080f, girado = true)

        girado.cantoDaCasa(0, 0) shouldBe wireframe.cantoDaCasa(7, 7)
        girado.cantoDaCasa(4, 6) shouldBe wireframe.cantoDaCasa(3, 1)
    }

    @Test
    fun `deve achar a casa tocada nos dois sentidos`() {
        val girado = GeometriaTabuleiro(1080f, girado = true)
        val centroDeE2 = wireframe.cantoDaCasa(4, 1) + Offset(59f, 59f)

        wireframe.casaEm(centroDeE2) shouldBe CasaTabuleiro(4, 1)
        // O mesmo ponto da tela, com o tabuleiro girado, é d7
        girado.casaEm(centroDeE2) shouldBe CasaTabuleiro(3, 6)
    }

    @Test
    fun `nao deve achar casa fora do tabuleiro`() {
        wireframe.casaEm(Offset(10f, 500f)).shouldBeNull()
        wireframe.casaEm(Offset(500f, 5f)).shouldBeNull()
        wireframe.casaEm(Offset(1070f, 500f)).shouldBeNull()
        wireframe.casaEm(Offset(500f, wireframe.origem.y + 8 * wireframe.casa + 1f)).shouldBeNull()
    }
}

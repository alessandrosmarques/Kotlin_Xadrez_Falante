package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AtaquesTest {
    private fun atacadas(
        posicao: Posicao,
        atacante: Cor,
    ) = Casa64.filter { Ataques.atacada(posicao, casa(it), atacante) }.toSet()

    @Test
    fun `deve atacar com o peao so na diagonal da frente`() {
        // Dado: peão branco em e4 e peão preto em c6
        val posicao = posicaoDe("4k3/8/2p5/8/4P3/8/8/4K3 w - - 0 1")

        // Então: o branco ataca d5 e f5 (não e5 nem d3); o preto ataca b5 e d5
        Ataques.atacada(posicao, casa("d5"), Cor.BRANCA) shouldBe true
        Ataques.atacada(posicao, casa("f5"), Cor.BRANCA) shouldBe true
        Ataques.atacada(posicao, casa("e5"), Cor.BRANCA) shouldBe false
        Ataques.atacada(posicao, casa("d3"), Cor.BRANCA) shouldBe false
        Ataques.atacada(posicao, casa("b5"), Cor.PRETA) shouldBe true
        Ataques.atacada(posicao, casa("c5"), Cor.PRETA) shouldBe false
    }

    @Test
    fun `deve atacar com o cavalo nas oito casas do salto`() {
        // Dado: só o cavalo branco em d4 e os reis longe
        val posicao = posicaoDe("k7/8/8/8/3N4/8/8/7K w - - 0 1")

        // Então: casas do cavalo mais as três vizinhas do rei em h1
        atacadas(posicao, Cor.BRANCA) shouldBe setOf("b3", "b5", "c2", "c6", "e2", "e6", "f3", "f5", "g1", "g2", "h2")
    }

    @Test
    fun `deve parar o ataque da torre na primeira peca da linha`() {
        // Dado: torre preta em a8, peão branco em a4 no caminho
        val posicao = posicaoDe("r6k/8/8/8/P7/8/8/7K w - - 0 1")

        // Então: a4 está atacada (pode ser capturada), a3 não
        Ataques.atacada(posicao, casa("a4"), Cor.PRETA) shouldBe true
        Ataques.atacada(posicao, casa("a3"), Cor.PRETA) shouldBe false
        Ataques.atacada(posicao, casa("e8"), Cor.PRETA) shouldBe true
    }

    @Test
    fun `deve atacar na diagonal com bispo e dama mas nao com torre`() {
        // Dado: bispo branco em b2, dama branca em h3, torre branca em a8 ao lado do rei preto
        val posicao = posicaoDe("R6k/8/8/8/8/7Q/1B6/K7 b - - 0 1")

        // Então
        Ataques.atacada(posicao, casa("g7"), Cor.BRANCA) shouldBe true
        Ataques.atacada(posicao, casa("c8"), Cor.BRANCA) shouldBe true
        Ataques.atacada(posicao, casa("b8"), Cor.BRANCA) shouldBe true
        Ataques.atacada(posicao, casa("b6"), Cor.BRANCA) shouldBe false
    }

    @Test
    fun `deve dizer se o rei de cada cor esta em xeque`() {
        // Dado: torre preta em e8 dá xeque no rei branco em e1, e as brancas jogam
        val posicao = posicaoDe("k3r3/8/8/8/8/8/8/4K3 w - - 0 1")

        // Então
        Ataques.emXeque(posicao) shouldBe true
        Ataques.emXeque(posicao, Cor.PRETA) shouldBe false
        Ataques.emXeque(Posicao.inicial()) shouldBe false
    }

    @Test
    fun `nao deve haver xeque sem rei`() {
        Ataques.emXeque(Posicao.criar(emptyMap())) shouldBe false
    }

    private companion object {
        val Casa64 = "abcdefgh".flatMap { coluna -> (1..8).map { "$coluna$it" } }
    }
}

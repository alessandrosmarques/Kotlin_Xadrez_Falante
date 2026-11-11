package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Deslocamento
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ConversaoTabuleiroTest {
    private fun posicao(fen: String) = requireNotNull(Fen.ler(fen).valorOuNull())

    private fun lance(
        posicao: Posicao,
        uci: String,
    ) = GeradorLegal.lances(posicao).single { it.uci == uci }

    private fun casa(nome: String) = CasaTabuleiro("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)

    @Test
    fun `deve deslizar so a peca que andou num lance simples`() {
        val inicial = Posicao.inicial()

        val movimento = movimentoDe(inicial, lance(inicial, "g1f3"), porArrasto = false, numero = 1)

        movimento.deslocamentos shouldBe listOf(Deslocamento(casa("g1"), casa("f3")))
        movimento.capturada.shouldBeNull()
        movimento.numero shouldBe 1
    }

    @Test
    fun `nao deve deslizar de novo a peca que veio arrastada`() {
        val inicial = Posicao.inicial()

        val movimento = movimentoDe(inicial, lance(inicial, "e2e4"), porArrasto = true, numero = 2)

        movimento.deslocamentos.single().deslizar shouldBe false
    }

    @Test
    fun `deve derrubar a peca do destino na captura`() {
        // Cxe5 no wireframe da partida
        val antes = posicao("r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")

        val capturada = movimentoDe(antes, lance(antes, "f3e5"), porArrasto = false, numero = 1).capturada

        capturada?.figura shouldBe FiguraPeca.PEAO
        capturada?.lado shouldBe LadoPeca.PRETO
        capturada?.let { casa("e5") shouldBe CasaTabuleiro(it.coluna, it.fileira) }
    }

    @Test
    fun `deve derrubar o peao ao lado no en passant`() {
        val antes = posicao("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2")

        val capturada = movimentoDe(antes, lance(antes, "e5d6"), porArrasto = false, numero = 1).capturada

        capturada?.let { CasaTabuleiro(it.coluna, it.fileira) } shouldBe casa("d5")
    }

    @Test
    fun `deve levar a torre junto nos dois roques`() {
        val antes = posicao("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val pretas = posicao("r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1")

        movimentoDe(antes, lance(antes, "e1g1"), porArrasto = false, numero = 1).deslocamentos shouldBe
            listOf(Deslocamento(casa("e1"), casa("g1")), Deslocamento(casa("h1"), casa("f1")))
        movimentoDe(pretas, lance(pretas, "e8c8"), porArrasto = true, numero = 1).deslocamentos shouldBe
            listOf(Deslocamento(casa("e8"), casa("c8"), deslizar = false), Deslocamento(casa("a8"), casa("d8")))
    }
}

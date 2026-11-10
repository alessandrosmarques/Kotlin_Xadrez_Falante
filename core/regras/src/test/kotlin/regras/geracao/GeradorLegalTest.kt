package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GeradorLegalTest {
    private fun destinosDa(
        fen: String,
        origem: String,
    ) = GeradorLegal.lancesDa(posicaoDe(fen), casa(origem)).map { it.destino.nome }

    @Nested
    inner class Cravada {
        @Test
        fun `peca cravada na coluna so anda pela propria coluna`() {
            // Dado: torre branca em e4 entre o rei em e1 e a torre preta em e8
            val fen = "k3r3/8/8/8/4R3/8/8/4K3 w - - 0 1"

            // Então: pode subir até capturar em e8 ou descer até e2, nunca sair da coluna
            destinosDa(fen, "e4") shouldContainExactlyInAnyOrder listOf("e2", "e3", "e5", "e6", "e7", "e8")
        }

        @Test
        fun `cavalo cravado na diagonal nao tem lance`() {
            // Dado: cavalo em d2 entre o rei em e1 e o bispo preto em a5
            val fen = "k7/8/8/b7/8/8/3N4/4K3 w - - 0 1"

            // Então
            destinosDa(fen, "d2").shouldBeEmpty()
        }

        @Test
        fun `peao cravado so captura a peca que crava`() {
            // Dado: peão em d2 cravado pelo bispo de b4, que ele não alcança, e peão em f2
            // cravado pelo bispo de g3, que ele pode capturar
            val fen = "k7/8/8/8/1b6/6b1/3P1P2/4K3 w - - 0 1"

            // Então
            destinosDa(fen, "d2").shouldBeEmpty()
            destinosDa(fen, "f2") shouldBe listOf("g3")
        }
    }

    @Nested
    inner class Xeque {
        @Test
        fun `em xeque so valem lances que tiram o rei do xeque`() {
            // Dado: torre preta em e8 dá xeque; a torre branca em a2 pode cobrir em e2
            val posicao = posicaoDe("4r2k/8/8/8/8/8/R7/4K3 w - - 0 1")

            // Quando
            val lances = GeradorLegal.lances(posicao).map { it.uci }

            // Então: cobrir em e2 ou sair da coluna e
            lances shouldContainExactlyInAnyOrder listOf("a2e2", "e1d1", "e1f1", "e1d2", "e1f2")
        }

        @Test
        fun `no xeque duplo so o rei mexe`() {
            // Dado: torre em e8 e bispo em b4 dão xeque juntos; a torre branca não resolve os dois
            val posicao = posicaoDe("4r2k/8/8/8/1b6/8/R7/4K3 w - - 0 1")

            // Quando
            val lances = GeradorLegal.lances(posicao)

            // Então
            lances.map { posicao[it.origem]?.tipo }.toSet() shouldBe setOf(TipoPeca.REI)
            lances.map { it.destino.nome } shouldContainExactlyInAnyOrder listOf("d1", "f1", "f2")
        }

        @Test
        fun `peca que sai da linha e descobre xeque no proprio rei e ilegal`() {
            // Dado: bispo branco em e2 tapa a coluna entre o rei em e1 e a torre preta em e8
            val fen = "k3r3/8/8/8/8/8/4B3/4K3 w - - 0 1"

            // Então: o bispo não tem nenhum lance
            destinosDa(fen, "e2").shouldBeEmpty()
        }

        @Test
        fun `xeque descoberto no adversario e lance legal`() {
            // Dado: cavalo branco em e4 entre a torre branca em e1 e o rei preto em e8
            val posicao = posicaoDe("4k3/8/8/8/4N3/8/8/K3R3 w - - 0 1")

            // Quando: o cavalo sai para c5
            val lance = GeradorLegal.lancesDa(posicao, casa("e4")).single { it.destino == casa("c5") }

            // Então: as pretas ficam em xeque da torre
            Ataques.emXeque(posicao.aplicar(lance), Cor.PRETA) shouldBe true
        }
    }

    @Nested
    inner class Rei {
        @Test
        fun `rei nao anda para casa atacada`() {
            // Dado: torre preta em d8 controla a coluna d
            val fen = "k2r4/8/8/8/8/8/8/4K3 w - - 0 1"

            // Então
            destinosDa(fen, "e1") shouldContainExactlyInAnyOrder listOf("e2", "f1", "f2")
        }

        @Test
        fun `rei nao chega perto do rei adversario`() {
            // Dado: reis em e4 e e6
            val fen = "8/8/4k3/8/4K3/8/8/8 w - - 0 1"

            // Então: d5, e5 e f5 ficam proibidas
            destinosDa(fen, "e4") shouldContainExactlyInAnyOrder listOf("d3", "e3", "f3", "d4", "f4")
        }

        @Test
        fun `rei nao captura peca defendida`() {
            // Dado: peão preto em d2 dá xeque e é defendido pelo cavalo em b3
            val fen = "k7/8/8/8/8/1n6/3p4/4K3 w - - 0 1"

            // Quando
            val destinos = destinosDa(fen, "e1")

            // Então
            destinos shouldNotContain "d2"
            destinos shouldContainExactlyInAnyOrder listOf("d1", "e2", "f1", "f2")
        }

        @Test
        fun `rei nao foge na mesma linha do xeque`() {
            // Dado: torre preta em e8 dá xeque no rei em e4; e3 continua na linha da torre
            val fen = "k3r3/8/8/8/4K3/8/8/8 w - - 0 1"

            // Então
            destinosDa(fen, "e4") shouldNotContain "e3"
            destinosDa(fen, "e4") shouldContain "d3"
        }
    }

    @Nested
    inner class PosicaoInteira {
        @Test
        fun `deve ter vinte lances legais na posicao inicial`() {
            GeradorLegal.lances(Posicao.inicial()) shouldHaveSize 20
        }

        @Test
        fun `deve bater com o perft 1 sem roque nem en passant nas posicoes de referencia`() {
            // Totais de perft 1 da wiki Chess Programming, menos os roques e en passant que
            // ainda não são gerados (passo 13): Kiwipete 48 − 2 roques; perft 5 44 − 1 roque
            GeradorLegal.lances(posicaoDe(PosicoesConhecidas.KIWIPETE)) shouldHaveSize 46
            GeradorLegal.lances(posicaoDe(PosicoesConhecidas.PERFT_3)) shouldHaveSize 14
            GeradorLegal.lances(posicaoDe(PosicoesConhecidas.PERFT_4)) shouldHaveSize 6
            GeradorLegal.lances(posicaoDe(PosicoesConhecidas.PERFT_5)) shouldHaveSize 43
            GeradorLegal.lances(posicaoDe(PosicoesConhecidas.PERFT_6)) shouldHaveSize 46
        }

        @Test
        fun `nao deve dar lance para peca de quem nao joga`() {
            GeradorLegal.lancesDa(Posicao.inicial(), casa("g8")).shouldBeEmpty()
            GeradorLegal.lancesDa(Posicao.inicial(), casa("e4")).shouldBeEmpty()
        }

        @Test
        fun `deve ficar sem lances no xeque-mate`() {
            // Dado: mate do pastor
            val posicao = posicaoDe("r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4")

            // Então
            GeradorLegal.lances(posicao).shouldBeEmpty()
            Ataques.emXeque(posicao) shouldBe true
        }
    }
}

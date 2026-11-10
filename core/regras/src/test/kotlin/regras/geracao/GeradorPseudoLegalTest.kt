package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.testes.ConstrutorPosicao
import io.github.alessandrosmarques.xadrezbruxo.testes.posicao
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Cada peça em posições isoladas. Os reis ficam em h2 (brancas) e a8 (pretas) quando não
 * participam do teste: são casas fora das linhas e saltos que as peças em d4 alcançam.
 */
class GeradorPseudoLegalTest {
    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome))

    private fun montar(
        reiBranco: String = "h2",
        reiPreto: String = "a8",
        bloco: ConstrutorPosicao.() -> Unit,
    ): Posicao {
        val fen =
            posicao {
                peca('K', reiBranco)
                peca('k', reiPreto)
                bloco()
            }
        return requireNotNull(Fen.ler(fen).valorOuNull()) { "posição de teste inválida: $fen" }
    }

    private fun lancesDa(
        posicao: Posicao,
        origem: String,
    ): List<Lance> = GeradorPseudoLegal.lancesDa(posicao, casa(origem))

    private fun destinos(lances: List<Lance>) = lances.map { it.destino.nome }

    @Nested
    inner class Cavalo {
        @Test
        fun `deve saltar para as oito casas no centro do tabuleiro`() {
            // Dado
            val posicao = montar { peca('N', "d4") }

            // Então
            destinos(lancesDa(posicao, "d4")) shouldContainExactlyInAnyOrder
                listOf("b3", "b5", "c2", "c6", "e2", "e6", "f3", "f5")
        }

        @Test
        fun `deve ter so duas casas no canto`() {
            val posicao = montar { peca('N', "a1") }

            destinos(lancesDa(posicao, "a1")) shouldContainExactlyInAnyOrder listOf("b3", "c2")
        }

        @Test
        fun `deve pular por cima das pecas e nao cair em casa propria`() {
            // Dado: cercado por peões, um bispo próprio em e6 e um peão adversário em c6
            val posicao =
                montar {
                    peca('N', "d4")
                    listOf("c3", "d3", "e3", "c4", "e4", "c5", "d5", "e5").forEach { peca('P', it) }
                    peca('B', "e6")
                    peca('p', "c6")
                }

            // Quando
            val lances = lancesDa(posicao, "d4")

            // Então: o cerco não impede o salto; e6 fica de fora e c6 é captura
            destinos(lances) shouldContainExactlyInAnyOrder listOf("b3", "b5", "c2", "c6", "e2", "f3", "f5")
            lances.filter { it.captura }.map { it.destino.nome } shouldBe listOf("c6")
        }
    }

    @Nested
    inner class Bispo {
        @Test
        fun `deve deslizar pelas quatro diagonais ate a borda`() {
            val posicao = montar { peca('B', "d4") }

            lancesDa(posicao, "d4") shouldHaveSize 13
        }

        @Test
        fun `deve parar antes da peca propria e na peca adversaria`() {
            // Dado: peão próprio em f6 e peão adversário em b6
            val posicao =
                montar {
                    peca('B', "d4")
                    peca('P', "f6")
                    peca('p', "b6")
                }

            // Quando
            val lances = lancesDa(posicao, "d4")

            // Então: chega a e5 mas não a f6; captura em b6 e não passa para a7
            destinos(lances) shouldContainExactlyInAnyOrder
                listOf("e5", "c5", "b6", "c3", "b2", "a1", "e3", "f2", "g1")
            lances.single { it.destino == casa("b6") }.captura shouldBe true
        }
    }

    @Nested
    inner class Torre {
        @Test
        fun `deve ter catorze casas no tabuleiro vazio`() {
            val posicao = montar(reiBranco = "h8", reiPreto = "f6") { peca('R', "a1") }

            lancesDa(posicao, "a1") shouldHaveSize 14
        }

        @Test
        fun `deve parar na primeira peca de cada linha`() {
            // Dado: torre em d4, peão próprio em d6, cavalo adversário em f4
            val posicao =
                montar {
                    peca('R', "d4")
                    peca('P', "d6")
                    peca('n', "f4")
                }

            // Então
            destinos(lancesDa(posicao, "d4")) shouldContainExactlyInAnyOrder
                listOf("d5", "d3", "d2", "d1", "e4", "f4", "c4", "b4", "a4")
        }
    }

    @Nested
    inner class Dama {
        @Test
        fun `deve somar os movimentos de torre e bispo`() {
            val posicao = montar { peca('Q', "d4") }

            lancesDa(posicao, "d4") shouldHaveSize 27
        }
    }

    @Nested
    inner class Rei {
        @Test
        fun `deve andar uma casa nas oito direcoes`() {
            val posicao = montar(reiBranco = "e4") {}

            destinos(lancesDa(posicao, "e4")) shouldContainExactlyInAnyOrder
                listOf("d3", "e3", "f3", "d4", "f4", "d5", "e5", "f5")
        }

        @Test
        fun `deve ter tres casas no canto`() {
            val posicao = montar(reiBranco = "h1") {}

            destinos(lancesDa(posicao, "h1")) shouldContainExactlyInAnyOrder listOf("g1", "g2", "h2")
        }

        @Test
        fun `deve capturar adversario e nao pisar em peca propria`() {
            // Dado: cavalo próprio em e2 e bispo adversário em f2
            val posicao =
                montar(reiBranco = "e1") {
                    peca('N', "e2")
                    peca('b', "f2")
                }

            // Quando
            val lances = lancesDa(posicao, "e1")

            // Então: sem direito de roque na posição, só os passos do rei
            destinos(lances) shouldContainExactlyInAnyOrder listOf("d1", "f1", "d2", "f2")
            lances.single { it.destino == casa("f2") }.captura shouldBe true
        }
    }

    @Nested
    inner class Peao {
        @Test
        fun `deve avancar uma ou duas casas da fileira inicial`() {
            // Dado
            val posicao = montar { peca('P', "e2") }

            // Quando
            val lances = lancesDa(posicao, "e2")

            // Então
            destinos(lances) shouldContainExactlyInAnyOrder listOf("e3", "e4")
            lances.single { it.destino == casa("e4") }.especial shouldBe LanceEspecial.AVANCO_DUPLO
            lances.single { it.destino == casa("e3") }.especial shouldBe LanceEspecial.NENHUM
        }

        @Test
        fun `nao deve avancar duas casas fora da fileira inicial`() {
            val posicao = montar { peca('P', "e3") }

            destinos(lancesDa(posicao, "e3")) shouldBe listOf("e4")
        }

        @Test
        fun `nao deve avancar quando a casa da frente esta ocupada`() {
            // Dado: qualquer peça na frente bloqueia, inclusive adversária (peão não captura reto)
            val bloqueadoNaPrimeira =
                montar {
                    peca('P', "e2")
                    peca('n', "e3")
                }
            val bloqueadoNaSegunda =
                montar {
                    peca('P', "e2")
                    peca('N', "e4")
                }

            // Então
            lancesDa(bloqueadoNaPrimeira, "e2").shouldBeEmpty()
            destinos(lancesDa(bloqueadoNaSegunda, "e2")) shouldBe listOf("e3")
        }

        @Test
        fun `deve capturar na diagonal so peca adversaria`() {
            // Dado: adversário em d3, peça própria em f3
            val posicao =
                montar {
                    peca('P', "e2")
                    peca('r', "d3")
                    peca('N', "f3")
                }

            // Quando
            val capturas = lancesDa(posicao, "e2").filter { it.captura }

            // Então
            destinos(capturas) shouldBe listOf("d3")
        }

        @Test
        fun `nao deve capturar dando a volta pela borda`() {
            // Dado: peão em a2 com peças adversárias em b3 e em h3 (que fica "à esquerda" no vetor)
            val posicao =
                montar(reiBranco = "e1") {
                    peca('P', "a2")
                    peca('n', "b3")
                    peca('n', "h3")
                }

            // Então
            destinos(lancesDa(posicao, "a2").filter { it.captura }) shouldBe listOf("b3")
        }

        @Test
        fun `deve andar para baixo quando e preto`() {
            // Dado
            val posicao =
                montar {
                    peca('p', "d7")
                    peca('B', "e6")
                }

            // Então
            destinos(lancesDa(posicao, "d7")) shouldContainExactlyInAnyOrder listOf("d6", "d5", "e6")
        }

        @Test
        fun `deve gerar as quatro promocoes ao chegar na ultima fileira`() {
            // Dado: peão em g7 com a casa g8 livre e uma torre preta em h8 para capturar
            val posicao =
                montar(reiPreto = "a6") {
                    peca('P', "g7")
                    peca('r', "h8")
                }

            // Quando
            val lances = lancesDa(posicao, "g7")

            // Então: 4 avançando e 4 capturando, sempre com o tipo da promoção
            lances.map { it.uci } shouldContainExactlyInAnyOrder
                listOf("g7g8q", "g7g8r", "g7g8b", "g7g8n", "g7h8q", "g7h8r", "g7h8b", "g7h8n")
            lances.filter { it.captura }.map { it.promocao } shouldContainExactlyInAnyOrder
                listOf(TipoPeca.DAMA, TipoPeca.TORRE, TipoPeca.BISPO, TipoPeca.CAVALO)
        }

        @Test
        fun `deve promover tambem o peao preto na primeira fileira`() {
            val posicao = montar(reiBranco = "h3") { peca('p', "b2") }

            lancesDa(posicao, "b2").map { it.uci } shouldContainExactlyInAnyOrder
                listOf("b2b1q", "b2b1r", "b2b1b", "b2b1n")
        }
    }

    @Nested
    inner class PosicaoInteira {
        @Test
        fun `deve gerar os vinte lances da posicao inicial`() {
            // Quando
            val lances = GeradorPseudoLegal.lances(Posicao.inicial())

            // Então: 16 de peão e 4 de cavalo
            lances shouldHaveSize 20
            lances.count { it.origem.nome in listOf("b1", "g1") } shouldBe 4
        }

        @Test
        fun `deve gerar so os lances de quem joga`() {
            // Dado: depois de 1.e4, as pretas jogam
            val posicao =
                requireNotNull(
                    Fen.ler("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1").valorOuNull(),
                )

            // Então
            val lances = GeradorPseudoLegal.lances(posicao)
            lances shouldHaveSize 20
            lances.all { it.origem.fileira >= 6 } shouldBe true
        }

        @Test
        fun `deve gerar os lances na mesma ordem toda vez`() {
            val posicao = Posicao.inicial()

            GeradorPseudoLegal.lances(posicao) shouldBe GeradorPseudoLegal.lances(posicao)
            GeradorPseudoLegal.lances(posicao).first().uci shouldBe "b1c3"
        }

        @Test
        fun `deve gerar lances da peca adversaria quando pedido pela casa`() {
            // Dado: brancas jogam, mas a pergunta é o que o cavalo preto alcança
            val posicao = Posicao.inicial()

            // Então
            destinos(GeradorPseudoLegal.lancesDa(posicao, casa("g8"))) shouldContainExactlyInAnyOrder listOf("f6", "h6")
        }

        @Test
        fun `nao deve gerar lances de casa vazia`() {
            GeradorPseudoLegal.lancesDa(Posicao.inicial(), casa("e4")).shouldBeEmpty()
        }
    }
}

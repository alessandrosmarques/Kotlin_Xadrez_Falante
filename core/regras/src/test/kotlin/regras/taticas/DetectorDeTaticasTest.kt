package io.github.alessandrosmarques.xadrezbruxo.regras.taticas

import io.github.alessandrosmarques.xadrezbruxo.regras.casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Uma posição de exemplo e posições de "falso positivo" para cada tática (passo 17). */
class DetectorDeTaticasTest {
    @Nested
    inner class Garfo {
        @Test
        fun `deve achar o garfo de cavalo no rei e na torre`() {
            // Cavalo branco em c7 dá xeque no rei de e8 e ataca a torre de a8
            val garfo = DetectorDeTaticas.garfos(posicaoDe("r3k3/2N5/8/8/8/8/8/4K3 b - - 0 1"), Cor.BRANCA).single()

            garfo.atacante shouldBe casa("c7")
            garfo.alvos shouldContainExactlyInAnyOrder listOf(casa("a8"), casa("e8"))
        }

        @Test
        fun `deve achar o garfo de peao em duas pecas maiores`() {
            // Peão branco em d5 ataca cavalo em c6 e bispo em e6, ambos defendidos
            val posicao = posicaoDe("4k3/3p4/2n1b3/3P4/8/8/8/4K3 w - - 0 1")

            DetectorDeTaticas.garfos(posicao, Cor.BRANCA) shouldBe
                listOf(Tatica.Garfo(casa("d5"), listOf(casa("c6"), casa("e6"))))
        }

        @Test
        fun `nao deve ver garfo em pecas defendidas que valem menos`() {
            // Cavalo em d4 ataca os peões de c6 e e6, os dois defendidos pelo peão de d7
            DetectorDeTaticas.garfos(posicaoDe("4k3/3p4/2p1p3/8/3N4/8/8/4K3 w - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }

        @Test
        fun `nao deve ver garfo com um alvo so`() {
            DetectorDeTaticas.garfos(posicaoDe("r3k3/8/1N6/8/8/8/8/4K3 b - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }
    }

    @Nested
    inner class Cravada {
        @Test
        fun `deve achar a cravada absoluta contra o rei`() {
            // Bispo em b5 crava o cavalo de c6 contra o rei de e8
            DetectorDeTaticas.cravadas(posicaoDe("4k3/8/2n5/1B6/8/8/8/4K3 w - - 0 1"), Cor.BRANCA) shouldBe
                listOf(Tatica.Cravada(casa("b5"), casa("c6"), casa("e8"), absoluta = true))
        }

        @Test
        fun `deve achar a cravada relativa contra a dama`() {
            // Torre em d1 crava o cavalo de d5 contra a dama de d8
            DetectorDeTaticas.cravadas(posicaoDe("3qk3/8/8/3n4/8/8/8/3RK3 w - - 0 1"), Cor.BRANCA) shouldBe
                listOf(Tatica.Cravada(casa("d1"), casa("d5"), casa("d8"), absoluta = false))
        }

        @Test
        fun `nao deve ver cravada com a peca mais valiosa na frente`() {
            // Bispo em g2 vê a dama em d5 e o cavalo em c6 atrás: é espeto, não cravada
            DetectorDeTaticas.cravadas(posicaoDe("4k3/8/2n5/3q4/8/8/6B1/4K3 w - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }

        @Test
        fun `nao deve ver cravada com peca propria atras`() {
            DetectorDeTaticas.cravadas(posicaoDe("4k3/8/2N5/3n4/8/8/6B1/4K3 w - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }
    }

    @Nested
    inner class PecaPendurada {
        @Test
        fun `deve achar a torre atacada e sem defesa`() {
            // Bispo em c3 ataca a torre de a5, que ninguém defende
            DetectorDeTaticas.pecasPenduradas(posicaoDe("4k3/8/8/r7/8/2B5/8/4K3 w - - 0 1"), Cor.BRANCA) shouldBe
                listOf(Tatica.PecaPendurada(casa("a5")))
        }

        @Test
        fun `nao deve ver peca pendurada se ela tem defesa`() {
            // O peão de b6 defende a torre
            DetectorDeTaticas
                .pecasPenduradas(
                    posicaoDe("4k3/8/1p6/r7/8/2B5/8/4K3 w - - 0 1"),
                    Cor.BRANCA,
                ).shouldBeEmpty()
        }

        @Test
        fun `nao deve ver peca pendurada sem ataque nem o rei`() {
            // Cavalo preto em h5 sem defesa, mas ninguém o ataca; o rei nunca conta
            DetectorDeTaticas.pecasPenduradas(posicaoDe("4k3/8/8/7n/8/8/8/4K3 w - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }

        @Test
        fun `deve mostrar a peca propria em risco quando perguntado pelo adversario`() {
            // O mesmo detector, a favor das pretas, aponta o cavalo branco pendurado em e4
            DetectorDeTaticas.pecasPenduradas(posicaoDe("4k3/8/8/8/4N3/8/8/K3r3 w - - 0 1"), Cor.PRETA) shouldBe
                listOf(Tatica.PecaPendurada(casa("e4")))
        }
    }

    @Nested
    inner class AmeacaDeMate {
        @Test
        fun `deve achar a ameaca de mate do corredor mesmo na vez do adversario`() {
            // As pretas jogam, mas as brancas ameaçam Ta8#
            val ameacas = DetectorDeTaticas.ameacasDeMate(posicaoDe("6k1/5ppp/8/8/8/8/8/R5K1 b - - 0 1"), Cor.BRANCA)

            ameacas.map { it.lance.uci } shouldBe listOf("a1a8")
        }

        @Test
        fun `deve achar o mate em 1 na vez de quem ataca`() {
            val ameacas = DetectorDeTaticas.ameacasDeMate(posicaoDe("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1"), Cor.BRANCA)

            ameacas.map { it.lance.uci } shouldBe listOf("a1a8")
        }

        @Test
        fun `nao deve ver mate quando o rei tem escape`() {
            // Com o peão em h6 o rei foge para h7: Ta8+ é só xeque
            DetectorDeTaticas.ameacasDeMate(posicaoDe("6k1/5pp1/7p/8/8/8/8/R5K1 b - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }

        @Test
        fun `nao deve perguntar por mate quando o adversario esta em xeque`() {
            // As pretas estão em xeque da torre: não faz sentido as brancas "jogarem de novo"
            DetectorDeTaticas.ameacasDeMate(posicaoDe("R5k1/5ppp/8/8/8/8/8/6K1 b - - 0 1"), Cor.BRANCA).shouldBeEmpty()
        }
    }

    @Nested
    inner class AtaqueDescoberto {
        @Test
        fun `deve achar o ataque descoberto da torre na dama`() {
            // Cavalo branco em e4 tapa a coluna entre a torre de e1 e a dama de e7
            DetectorDeTaticas.ataquesDescobertos(posicaoDe("4k3/4q3/8/8/4N3/8/8/4RK2 w - - 0 1"), Cor.BRANCA) shouldBe
                listOf(Tatica.AtaqueDescoberto(casa("e4"), casa("e1"), casa("e7")))
        }

        @Test
        fun `nao deve ver ataque descoberto quando a peca da frente e adversaria`() {
            // Com o cavalo preto em e4 é cravada, não ataque descoberto
            val posicao = posicaoDe("4k3/4q3/8/8/4n3/8/8/4RK2 w - - 0 1")

            DetectorDeTaticas.ataquesDescobertos(posicao, Cor.BRANCA).shouldBeEmpty()
            DetectorDeTaticas.cravadas(posicao, Cor.BRANCA) shouldBe
                listOf(Tatica.Cravada(casa("e1"), casa("e4"), casa("e7"), absoluta = false))
        }

        @Test
        fun `nao deve ver ataque descoberto em alvo defendido e barato`() {
            // O alvo é um peão defendido pelo peão de d7
            DetectorDeTaticas
                .ataquesDescobertos(
                    posicaoDe("4k3/3p4/4p3/8/4N3/8/8/4RK2 w - - 0 1"),
                    Cor.BRANCA,
                ).shouldBeEmpty()
        }

        @Test
        fun `nao deve ver ataque descoberto se a peca da frente so anda na linha`() {
            // Peão branco em e4 sem nada para capturar: só avança pela própria coluna, na frente da torre
            DetectorDeTaticas
                .ataquesDescobertos(posicaoDe("4k3/4q3/8/8/4P3/8/8/4RK2 w - - 0 1"), Cor.BRANCA)
                .shouldBeEmpty()
        }
    }

    @Test
    fun `deve juntar todas as taticas a favor de uma cor`() {
        // Garfo do cavalo em c7 no rei e na torre
        val taticas = DetectorDeTaticas.detectar(posicaoDe("r3k3/2N5/8/8/8/8/8/4K3 b - - 0 1"), Cor.BRANCA)

        taticas.filterIsInstance<Tatica.Garfo>().single().atacante shouldBe casa("c7")
    }

    @Test
    fun `nao deve achar tatica nenhuma na posicao inicial`() {
        DetectorDeTaticas.detectar(Posicao.inicial(), Cor.BRANCA).shouldBeEmpty()
        DetectorDeTaticas.detectar(Posicao.inicial(), Cor.PRETA).shouldBeEmpty()
    }

    @Test
    fun `deve dar os valores classicos das pecas`() {
        listOf(TipoPeca.PEAO, TipoPeca.CAVALO, TipoPeca.BISPO, TipoPeca.TORRE, TipoPeca.DAMA).map { valor(it) } shouldBe
            listOf(1, 3, 3, 5, 9)
    }
}

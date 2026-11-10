package io.github.alessandrosmarques.xadrezbruxo.testes

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test

class ConstrutorPosicaoTest {
    @Test
    fun `deve gerar o FEN da posicao inicial quando monta as 32 pecas`() {
        // Dado: as peças na casa de origem, com todos os roques
        val colunas = "abcdefgh"
        val fundo = "RNBQKBNR"

        // Quando
        val fen =
            posicao {
                colunas.forEachIndexed { i, coluna ->
                    peca(fundo[i], "${coluna}1")
                    peca('P', "${coluna}2")
                    peca('p', "${coluna}7")
                    peca(fundo[i].lowercaseChar(), "${coluna}8")
                }
                roques = "KQkq"
            }

        // Então
        fen shouldBe PosicoesConhecidas.INICIAL
    }

    @Test
    fun `deve agrupar casas vazias e registrar vez e en passant`() {
        // Dado: só os reis e um peão preto que acabou de avançar duas casas (e7–e5)
        val fen =
            posicao {
                peca('K', "e1")
                peca('k', "e8")
                peca('p', "e5")
                enPassant = "e6"
                meiosLances = 0
                numeroLance = 2
            }

        // Então
        fen shouldBe "4k3/8/8/4p3/8/8/8/4K3 w - e6 0 2"
    }

    @Test
    fun `deve recusar duas pecas na mesma casa`() {
        // Dado / Quando
        val erro =
            shouldThrow<IllegalArgumentException> {
                posicao {
                    peca('K', "e1")
                    peca('Q', "e1")
                }
            }

        // Então
        erro.message shouldContain "e1"
    }

    @Test
    fun `deve recusar casa fora do tabuleiro`() {
        shouldThrow<IllegalArgumentException> {
            posicao { peca('K', "i9") }
        }
    }

    @Test
    fun `deve recusar en passant fora da terceira ou sexta fileira`() {
        shouldThrow<IllegalArgumentException> {
            posicao { enPassant = "e4" }
        }
    }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.fim

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

class ZobristTest {
    private fun hash(fen: String) = Zobrist.hash(posicaoDe(fen))

    @Test
    fun `deve dar o mesmo hash para a mesma posicao`() {
        Zobrist.hash(Posicao.inicial()) shouldBe Zobrist.hash(Posicao.inicial())
    }

    @Test
    fun `deve dar o mesmo hash quando lances diferentes chegam na mesma posicao`() {
        // 1.Cf3 Cf6 2.Cc3 e 1.Cc3 Cf6 2.Cf3 chegam à mesma posição (transposição)
        val a = jogar(Posicao.inicial(), "g1f3", "g8f6", "b1c3").last()
        val b = jogar(Posicao.inicial(), "b1c3", "g8f6", "g1f3").last()

        Zobrist.hash(a) shouldBe Zobrist.hash(b)
    }

    @Test
    fun `deve separar posicoes com vez ou roques diferentes`() {
        val base = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"

        hash(base) shouldNotBe hash("r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1")
        hash(base) shouldNotBe hash("r3k2r/8/8/8/8/8/8/R3K2R w Kkq - 0 1")
        hash(base) shouldNotBe hash("r3k2r/8/8/8/8/8/8/R3K2R w KQk - 0 1")
    }

    @Test
    fun `deve ignorar a casa de en passant sem captura possivel`() {
        // Depois de 1.e4 nenhum peão preto alcança e3: a posição é a mesma com ou sem a casa
        hash("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1") shouldBe
            hash("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")
    }

    @Test
    fun `deve separar a posicao com captura en passant possivel`() {
        // O peão de e5 pode capturar en passant em d6: são posições diferentes (FIDE 9.2.3.1)
        hash("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2") shouldNotBe hash("4k3/8/8/3pP3/8/8/8/4K3 w - - 0 2")
    }

    @Test
    fun `deve ignorar os contadores`() {
        hash("4k3/8/8/8/8/8/8/4K3 w - - 0 1") shouldBe hash("4k3/8/8/8/8/8/8/4K3 w - - 37 80")
    }
}

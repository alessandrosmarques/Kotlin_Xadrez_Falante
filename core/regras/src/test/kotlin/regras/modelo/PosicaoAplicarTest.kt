package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

import io.github.alessandrosmarques.xadrezbruxo.regras.casa
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** `Posicao.aplicar`: cada caso confere o FEN inteiro da posição resultante. */
class PosicaoAplicarTest {
    private fun aplicar(
        fen: String,
        lance: Lance,
    ): String = Fen.escrever(posicaoDe(fen).aplicar(lance))

    @Test
    fun `deve passar a vez e marcar en passant no avanco duplo`() {
        val depois =
            aplicar(
                Fen.escrever(Posicao.inicial()),
                Lance(casa("e2"), casa("e4"), especial = LanceEspecial.AVANCO_DUPLO),
            )

        depois shouldBe "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1"
    }

    @Test
    fun `deve somar o lance completo depois das pretas e contar meios-lances sem peao`() {
        // Dado: depois de 1.e4 c5, as brancas jogam Cf3
        val depois =
            aplicar(
                "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2",
                Lance(casa("g1"), casa("f3")),
            )

        // Então: o en passant some, o meio-lance conta e o número só sobe depois das pretas
        depois shouldBe "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2"
        aplicar(
            "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2",
            Lance(casa("b8"), casa("c6")),
        ) shouldBe "r1bqkbnr/pp1ppppp/2n5/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3"
    }

    @Test
    fun `deve zerar os meios-lances na captura`() {
        val depois = aplicar("4k3/8/8/3p4/4N3/8/8/4K3 w - - 7 30", Lance(casa("e4"), casa("d6")))
        val captura = aplicar("4k3/8/3p4/8/4N3/8/8/4K3 w - - 7 30", Lance(casa("e4"), casa("d6"), captura = true))

        depois shouldBe "4k3/8/3N4/3p4/8/8/8/4K3 b - - 8 30"
        captura shouldBe "4k3/8/3N4/8/8/8/8/4K3 b - - 0 30"
    }

    @Test
    fun `deve trocar o peao pela peca da promocao`() {
        val depois =
            aplicar("k7/4P3/8/8/8/8/8/4K3 w - - 0 1", Lance(casa("e7"), casa("e8"), promocao = TipoPeca.CAVALO))

        depois shouldBe "k3N3/8/8/8/8/8/8/4K3 b - - 0 1"
    }

    @Test
    fun `deve tirar o peao capturado en passant da casa ao lado`() {
        // Dado: o peão preto acabou de ir de d7 para d5, ao lado do peão branco de e5
        val depois =
            aplicar(
                "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2",
                Lance(casa("e5"), casa("d6"), captura = true, especial = LanceEspecial.EN_PASSANT),
            )

        depois shouldBe "4k3/8/3P4/8/8/8/8/4K3 b - - 0 2"
    }

    @Test
    fun `deve mover a torre junto no roque e tirar os dois direitos do rei`() {
        val fen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"

        aplicar(fen, Lance(casa("e1"), casa("g1"), especial = LanceEspecial.ROQUE_CURTO)) shouldBe
            "r3k2r/8/8/8/8/8/8/R4RK1 b kq - 1 1"
        aplicar(fen, Lance(casa("e1"), casa("c1"), especial = LanceEspecial.ROQUE_LONGO)) shouldBe
            "r3k2r/8/8/8/8/8/8/2KR3R b kq - 1 1"
        aplicar(
            "r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1",
            Lance(casa("e8"), casa("c8"), especial = LanceEspecial.ROQUE_LONGO),
        ) shouldBe
            "2kr3r/8/8/8/8/8/8/R3K2R w KQ - 1 2"
    }

    @Test
    fun `deve tirar o roque do lado da torre que saiu ou foi capturada`() {
        val fen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"

        // A torre de a1 sai: some o roque longo branco
        aplicar(fen, Lance(casa("a1"), casa("a5"))) shouldBe "r3k2r/8/8/R7/8/8/8/4K2R b Kkq - 1 1"
        // A torre de h1 captura a de h8: somem o curto branco e o curto preto
        aplicar(fen, Lance(casa("h1"), casa("h8"), captura = true)) shouldBe "r3k2R/8/8/8/8/8/8/R3K3 b Qq - 0 1"
    }

    @Test
    fun `deve perder os dois roques quando o rei anda sem rocar`() {
        aplicar("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1", Lance(casa("e1"), casa("e2"))) shouldBe
            "r3k2r/8/8/8/8/8/4K3/R6R b kq - 1 1"
    }

    @Test
    fun `nao deve mudar a posicao original`() {
        val inicial = Posicao.inicial()

        inicial.aplicar(Lance(casa("g1"), casa("f3")))

        inicial shouldBe Posicao.inicial()
    }

    @Test
    fun `deve falhar quando nao ha peca na origem`() {
        shouldThrow<IllegalStateException> { Posicao.inicial().aplicar(Lance(casa("e4"), casa("e5"))) }
    }
}

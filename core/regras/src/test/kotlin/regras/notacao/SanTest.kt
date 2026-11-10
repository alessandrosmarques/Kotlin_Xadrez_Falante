package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SanTest {
    /** SAN do lance em UCI na posição do FEN. */
    private fun san(
        fen: String,
        uci: String,
        idioma: IdiomaNotacao = IdiomaNotacao.PORTUGUES,
    ): String {
        val posicao = posicaoDe(fen)
        val lance = GeradorLegal.lances(posicao).single { it.uci == uci }
        return San.escrever(posicao, lance, idioma)
    }

    private fun ler(
        fen: String,
        texto: String,
        idioma: IdiomaNotacao = IdiomaNotacao.PORTUGUES,
    ): Resultado<Lance, ErroSan> = San.ler(posicaoDe(fen), texto, idioma)

    private val inicial = PosicoesConhecidas.INICIAL

    @Nested
    inner class Escrita {
        @Test
        fun `deve usar as letras em portugues e em ingles`() {
            san(inicial, "g1f3") shouldBe "Cf3"
            san(inicial, "g1f3", IdiomaNotacao.INGLES) shouldBe "Nf3"
            san(inicial, "e2e4") shouldBe "e4"
        }

        @Test
        fun `deve marcar captura xeque e mate`() {
            // Antes do mate do pastor: Dxf7 é captura com mate
            val antesDoMate = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4"

            san(antesDoMate, "h5f7") shouldBe "Dxf7#"
            san(antesDoMate, "c4f7") shouldBe "Bxf7+"
            san(antesDoMate, "h5f7", IdiomaNotacao.INGLES) shouldBe "Qxf7#"
        }

        @Test
        fun `deve escrever captura de peao com a coluna de origem e en passant sem marca`() {
            san("rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 2", "e4d5") shouldBe "exd5"
            san("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2", "e5d6") shouldBe "exd6"
        }

        @Test
        fun `deve escrever roque e promocao`() {
            san("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1", "e1g1") shouldBe "O-O"
            san("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1", "e1c1") shouldBe "O-O-O"
            san("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b7b8q") shouldBe "b8=D+"
            san("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b7b8n") shouldBe "b8=C"
            san("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b7b8q", IdiomaNotacao.INGLES) shouldBe "b8=Q+"
        }

        @Test
        fun `deve desambiguar pela coluna pela fileira ou pelas duas`() {
            // Cavalos em b1 e f1 alcançam d2: basta a coluna
            san("4k3/8/8/8/8/8/8/1N2KN2 w - - 0 1", "b1d2") shouldBe "Cbd2"
            // Torres em a1 e a5 alcançam a3: a coluna é a mesma, vai a fileira
            san("4k3/8/8/R7/8/8/8/R3K3 w - - 0 1", "a1a3") shouldBe "T1a3"
            // Damas em h4, e4 e h1 alcançam e1: a de h1 divide a coluna e a de e4 a fileira com h4
            san("8/k7/8/8/4Q2Q/8/K7/7Q w - - 0 1", "h4e1") shouldBe "Dh4e1"
        }

        @Test
        fun `nao deve desambiguar quando a outra peca esta cravada`() {
            // Os cavalos de b3 e e2 alcançam d4, mas o de e2 está cravado pela torre de e8
            san("4r2k/8/8/8/8/1N6/4N3/4K3 w - - 0 1", "b3d4") shouldBe "Cd4"
        }
    }

    @Nested
    inner class Leitura {
        @Test
        fun `deve ler lances em portugues e em ingles`() {
            ler(inicial, "Cf3").valorOuNull()?.uci shouldBe "g1f3"
            ler(inicial, "Nf3", IdiomaNotacao.INGLES).valorOuNull()?.uci shouldBe "g1f3"
            ler(inicial, "e4").valorOuNull()?.uci shouldBe "e2e4"
        }

        @Test
        fun `deve aceitar as variacoes comuns de escrita`() {
            val roques = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"

            ler(roques, "0-0").valorOuNull()?.uci shouldBe "e1g1"
            ler(roques, "O-O-O+").valorOuNull()?.uci shouldBe "e1c1"
            ler("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b8D").valorOuNull()?.uci shouldBe "b7b8q"
            ler("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2", "exd6 e.p.").valorOuNull()?.uci shouldBe "e5d6"
            ler(inicial, "Cgf3!?").valorOuNull()?.uci shouldBe "g1f3"
            ler(inicial, "Cg1f3").valorOuNull()?.uci shouldBe "g1f3"
        }

        @Test
        fun `deve ir e voltar entre lance e SAN em todos os lances da Kiwipete`() {
            val posicao = posicaoDe(PosicoesConhecidas.KIWIPETE)

            for (lance in GeradorLegal.lances(posicao)) {
                San.ler(posicao, San.escrever(posicao, lance)).valorOuNull() shouldBe lance
                San
                    .ler(
                        posicao,
                        San.escrever(posicao, lance, IdiomaNotacao.INGLES),
                        IdiomaNotacao.INGLES,
                    ).valorOuNull() shouldBe
                    lance
            }
        }

        @Test
        fun `deve recusar texto que nao e SAN`() {
            ler(inicial, "zz9").erroOuNull().shouldBeInstanceOf<ErroSan.Formato>()
            ler(inicial, "").erroOuNull().shouldBeInstanceOf<ErroSan.Formato>()
        }

        @Test
        fun `deve recusar lance ilegal`() {
            val erro = ler(inicial, "e5").erroOuNull()

            erro.shouldBeInstanceOf<ErroSan.Ilegal>()
            erro.mensagem shouldBe "'e5' não é lance legal nesta posição"
            ler(Fen.escrever(Posicao.inicial()), "O-O").erroOuNull().shouldBeInstanceOf<ErroSan.Ilegal>()
        }

        @Test
        fun `deve recusar lance ambiguo listando as opcoes`() {
            // Dado: dois cavalos alcançam d2 e o texto não diz qual
            val erro = ler("4k3/8/8/8/8/8/8/1N2KN2 w - - 0 1", "Cd2").erroOuNull()

            // Então
            erro.shouldBeInstanceOf<ErroSan.Ambiguo>()
            erro.candidatos.toSet() shouldBe setOf("b1d2", "f1d2")
        }

        @Test
        fun `deve exigir a peca da promocao`() {
            ler("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b8").erroOuNull().shouldBeInstanceOf<ErroSan.Ilegal>()
        }
    }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Arbitro
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.FimDePartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

class PgnTest {
    private val famosas: String =
        requireNotNull(javaClass.getResource("/pgn/partidas-famosas.pgn")) { "recurso de teste ausente" }.readText()

    private fun lerValido(texto: String): List<PartidaPgn> {
        val resultado = Pgn.ler(texto)
        return requireNotNull(resultado.valorOuNull()) { "PGN deveria ser válido: ${resultado.erroOuNull()?.mensagem}" }
    }

    /**
     * Posição final de cada partida famosa, calculada pelo oráculo `xadrez.py` (gerador validado
     * por perft, independente deste código).
     */
    private val finaisDoOraculo =
        listOf(
            "1n1Rkb1r/p4ppp/4q3/4p1B1/4P3/8/PPP2PPP/2K5 b k - 1 17",
            "r1bk3r/p2pBpNp/n4n2/1p1NP2P/6P1/3P4/P1P1K3/q5b1 b - - 1 23",
            "1r3kr1/pbpBBp1p/1b3P2/8/8/2P2q2/P4PPP/3R2K1 b - - 0 24",
            "r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4",
            "rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3",
            "rn1q1bnr/ppp1kB1p/3p2p1/3NN3/4P3/8/PPPP1PPP/R1BbK2R b KQ - 2 7",
            "1Q6/5pk1/2p3p1/1p2N2p/1b5P/1bn5/2r3P1/2K5 w - - 16 42",
            "rnbB1b1r/ppk2ppp/2p5/4q3/4n3/8/PPP2PPP/2KR1BNR b - - 3 11",
            "rn3r2/pbppq1p1/1p2pN2/8/3P2NP/6P1/PPPKBP1R/R5k1 b - - 6 18",
            "r3k1nr/ppp2ppp/2n5/4P3/2P3bq/2B5/PP1K2PP/RN1Q1BnR w kq - 6 11",
        )

    @Test
    fun `deve importar as dez partidas famosas ate a posicao final certa`() {
        // Quando
        val partidas = lerValido(famosas)

        // Então
        partidas shouldHaveSize 10
        partidas.zip(finaisDoOraculo).forEach { (partida, fenFinal) ->
            withClue(partida.cabecalhos["White"]) { Fen.escrever(partida.posicoes().last()) shouldBe fenFinal }
        }
    }

    @Test
    fun `deve reproduzir as mesmas posicoes depois de exportar e importar de novo`() {
        // Dado
        val originais = lerValido(famosas)

        // Quando
        val reimportadas = lerValido(Pgn.escrever(originais))

        // Então: mesmas posições, lance a lance, e os mesmos cabeçalhos
        reimportadas shouldHaveSize originais.size
        originais.zip(reimportadas).forEach { (original, copia) ->
            withClue(original.cabecalhos["White"]) {
                copia.posicoes() shouldBe original.posicoes()
                copia.resultado shouldBe original.resultado
                copia.cabecalhos["Event"] shouldBe original.cabecalhos["Event"]
            }
        }
    }

    @Test
    fun `deve terminar em mate as partidas que acabaram em mate`() {
        // As nove vitórias que terminam em mate (a Armadilha de Lasker para antes)
        val partidas = lerValido(famosas).filter { it.cabecalhos["Event"] != "Armadilha de Lasker" }

        partidas.forEach { partida ->
            withClue(partida.cabecalhos["White"]) {
                Arbitro.avaliar(partida.posicoes()).fim.shouldBeInstanceOf<FimDePartida.XequeMate>()
            }
        }
    }

    @Test
    fun `deve escrever os sete cabecalhos na ordem e os lances em SAN inglesa`() {
        // Dado
        val partida = lerValido(famosas).first()

        // Quando
        val texto = Pgn.escrever(partida)

        // Então
        texto shouldStartWith
            "[Event \"Paris\"]\n[Site \"Ópera de Paris\"]\n[Date \"1858.??.??\"]\n[Round \"?\"]\n" +
            "[White \"Paul Morphy\"]\n[Black \"Duque de Brunswick e Conde Isouard\"]\n[Result \"1-0\"]\n\n" +
            "1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5 6. Bc4 Nf6 7. Qb3 Qe7"
        texto shouldContain "12. O-O-O Rd8"
        texto shouldContain "17. Rd8# 1-0"
        texto.lines().all { it.length <= 80 } shouldBe true
    }

    @Test
    fun `deve gravar e ler o FEN de partida que nao comeca do inicio`() {
        // Dado: partida que começa numa posição com as pretas jogando
        val inicial = posicaoDe("4k3/8/8/8/8/8/4P3/4K3 b - - 0 30")
        val reiAnda = requireNotNull(San.ler(inicial, "Rd7").valorOuNull())
        val peaoAvanca = requireNotNull(San.ler(inicial.aplicar(reiAnda), "e4").valorOuNull())
        val partida = PartidaPgn(mapOf("Event" to "Final"), inicial, listOf(reiAnda, peaoAvanca))

        // Quando
        val texto = Pgn.escrever(partida)
        val lida = lerValido(texto).single()

        // Então
        texto shouldContain "[SetUp \"1\"]"
        texto shouldContain "[FEN \"4k3/8/8/8/8/8/4P3/4K3 b - - 0 30\"]"
        texto shouldContain "30... Kd7 31. e4 *"
        lida.inicial shouldBe inicial
        lida.posicoes() shouldBe partida.posicoes()
    }

    @Test
    fun `deve ignorar comentarios variantes NAGs e anotacoes`() {
        val texto =
            """
            [Event "Teste"]

            1. e4 {abertura do rei} e5 ; comentário até o fim da linha
            2. Nf3!? (2. f4 exf4 (2... d5) 3. Nf3) 2... Nc6 $1 3. Bb5 a6!! *
            """.trimIndent()

        val partida = lerValido(texto).single()

        partida.lances.map { it.uci } shouldBe listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6")
        partida.resultado shouldBe "*"
    }

    @Test
    fun `deve escapar aspas e barras nos cabecalhos`() {
        val partida = PartidaPgn(mapOf("Event" to "Torneio \"Bruxo\" C:\\xadrez"), Posicao.inicial(), emptyList())

        val texto = Pgn.escrever(partida)

        texto shouldContain "[Event \"Torneio \\\"Bruxo\\\" C:\\\\xadrez\"]"
        lerValido(texto).single().cabecalhos["Event"] shouldBe "Torneio \"Bruxo\" C:\\xadrez"
    }

    @Test
    fun `deve recusar PGN vazio`() {
        Pgn.ler("  \n ").erroOuNull() shouldBe ErroPgn.SemPartida
    }

    @Test
    fun `deve dizer a partida e o meio-lance do lance invalido`() {
        // Dado: a segunda partida tem um lance impossível no 3º meio-lance
        val texto = "[Event \"A\"]\n\n1. e4 e5 *\n\n[Event \"B\"]\n\n1. d4 d5 2. Ke3 *\n"

        // Quando
        val erro = Pgn.ler(texto)

        // Então
        val falha = erro.shouldBeInstanceOf<Resultado.Falha<ErroPgn>>().erro
        falha.shouldBeInstanceOf<ErroPgn.LanceInvalido>()
        falha.partida shouldBe 2
        falha.meioLance shouldBe 3
        falha.mensagem shouldContain "partida 2, meio-lance 3"
    }

    @Test
    fun `deve recusar cabecalho FEN invalido`() {
        val erro = Pgn.ler("[FEN \"8/8/8 w - - 0 1\"]\n\n*\n").erroOuNull()

        erro.shouldBeInstanceOf<ErroPgn.FenInvalido>()
        erro.mensagem shouldContain "partida 1"
    }
}

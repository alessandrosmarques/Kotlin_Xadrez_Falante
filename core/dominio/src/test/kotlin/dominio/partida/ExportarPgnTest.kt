package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Pgn
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.junit.jupiter.api.Test
import java.io.File
import java.time.LocalDate

class ExportarPgnTest {
    private val exportar = ExportarPgn()
    private val nomes =
        NomesDoPgn(evento = "Partida local", local = "XadrezBruxo", brancas = "Brancas", pretas = "Pretas")
    private val inicial = Fen.escrever(EstadoPartida.doHistorico().posicao)
    private val dia = LocalDate.of(2026, 11, 12)

    private fun partida(
        vararg lances: String,
        resultado: ResultadoPartida? = null,
        controle: ControleDeTempo = ControleDeTempo.SEM_RELOGIO,
    ) = PartidaSalva(
        controle = controle,
        girar = false,
        semente = 1L,
        fenInicial = inicial,
        lances = lances.toList(),
        resultado = resultado,
    )

    @Test
    fun `deve exportar os cabecalhos e os lances em SAN ingles`() {
        // Mate do louco, com relógio 5+3
        val pgn =
            requireNotNull(
                exportar(
                    partida("f2f3", "e7e5", "g2g4", "d8h4", controle = ControleDeTempo.CINCO_MAIS_TRES),
                    dia,
                    nomes,
                ),
            )

        pgn shouldContain "[Event \"Partida local\"]"
        pgn shouldContain "[Date \"2026.11.12\"]"
        pgn shouldContain "[White \"Brancas\"]"
        pgn shouldContain "[Result \"0-1\"]"
        pgn shouldContain "[TimeControl \"300+3\"]"
        pgn shouldContain "[Termination \"normal\"]"
        // A dama é Q no PGN, mesmo com a interface em português
        pgn shouldContain "1. f3 e5 2. g4 Qh4# 0-1"
    }

    @Test
    fun `deve marcar partida sem fim e queda da bandeira`() {
        val semFim = requireNotNull(exportar(partida("e2e4"), data = null, nomes))
        semFim shouldContain "[Result \"*\"]"
        semFim shouldContain "[Date \"????.??.??\"]"
        semFim shouldContain "[Termination \"unterminated\"]"
        semFim shouldContain "[TimeControl \"-\"]"

        val noTempo =
            requireNotNull(exportar(partida("e2e4", resultado = ResultadoPartida.TempoEsgotado(Cor.PRETA)), dia, nomes))
        noTempo shouldContain "[Result \"1-0\"]"
        noTempo shouldContain "[Termination \"time forfeit\"]"
    }

    @Test
    fun `deve ser lido de volta com os mesmos lances`() {
        // Roque, en passant e promoção: os lances que mais quebram exportadores
        // 1.e4 a6 2.e5 d5 3.exd6 e.p. Cf6 4.dxc7 Dd7 5.cxb8=D Txb8 6.Cf3 e6 7.Bc4 Be7 8.O-O O-O
        val lances =
            listOf(
                "e2e4",
                "a7a6",
                "e4e5",
                "d7d5",
                "e5d6",
                "g8f6",
                "d6c7",
                "d8d7",
                "c7b8q",
                "a8b8",
                "g1f3",
                "e7e6",
                "f1c4",
                "f8e7",
                "e1g1",
                "e8g8",
            )
        val salva = partida(*lances.toTypedArray(), resultado = ResultadoPartida.Abandono(Cor.BRANCA))

        val pgn = requireNotNull(exportar(salva, dia, nomes))
        val lida = requireNotNull(Pgn.ler(pgn).valorOuNull()).single()

        lida.lances.map { it.uci } shouldBe lances
        lida.resultado shouldBe "0-1"
        gravarExemplo("exemplo-xadrezbruxo.pgn", pgn)
    }

    @Test
    fun `deve juntar varias partidas e pular registro corrompido`() {
        val corrompida = partida("e2e5")
        val texto = exportar(listOf(partida("e2e4") to dia, corrompida to dia, partida("d2d4") to dia), nomes)

        requireNotNull(Pgn.ler(texto).valorOuNull()).map { it.lances.single().uci } shouldBe listOf("e2e4", "d2d4")
        exportar(corrompida, dia, nomes).shouldBeNull()
        gravarExemplo("exemplo-varias.pgn", texto)
    }

    // Arquivo para conferir o PGN num programa de xadrez de fora (doc 09, passo 28)
    private fun gravarExemplo(
        nome: String,
        pgn: String,
    ) {
        val pasta = File("build/pgn-exportado").apply { mkdirs() }
        File(pasta, nome).writeText(pgn)
    }
}

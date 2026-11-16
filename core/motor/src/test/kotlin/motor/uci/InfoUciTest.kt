package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** Leitura das linhas `info` do Stockfish (formato da 15.1). */
class InfoUciTest {
    @Test
    fun `deve ler profundidade, avaliacao, nos e linha principal`() {
        val linha =
            "info depth 12 seldepth 16 multipv 1 score cp 35 nodes 81234 nps 950000 hashfull 12 tbhits 0 time 85 " +
                "pv e2e4 e7e5 g1f3"

        InfoUci.ler(linha) shouldBe
            InfoUci(12, 1, Avaliacao.Centipeoes(35), listOf("e2e4", "e7e5", "g1f3"), 81234)
    }

    @Test
    fun `deve ler o numero da linha no multipv`() {
        InfoUci.ler("info depth 8 multipv 3 score cp -12 pv d2d4")?.multipv shouldBe 3
    }

    @Test
    fun `deve considerar a linha 1 quando nao ha multipv`() {
        InfoUci.ler("info depth 3 score cp 0 pv e2e4")?.multipv shouldBe 1
    }

    @Test
    fun `deve ler mate a favor e contra quem joga`() {
        InfoUci.ler("info depth 5 score mate 2 pv d1h5")?.avaliacao shouldBe Avaliacao.Mate(2)
        InfoUci.ler("info depth 5 score mate -3 pv e1e2")?.avaliacao shouldBe Avaliacao.Mate(-3)
    }

    @Test
    fun `deve converter mate em mais ou menos dez mil centipeoes`() {
        Avaliacao.Mate(2).emCentipeoes() shouldBe MATE_EM_CENTIPEOES
        Avaliacao.Mate(-1).emCentipeoes() shouldBe -MATE_EM_CENTIPEOES
        // "mate 0": quem joga já levou mate
        Avaliacao.Mate(0).emCentipeoes() shouldBe -MATE_EM_CENTIPEOES
        Avaliacao.Centipeoes(-40).emCentipeoes() shouldBe -40
    }

    @Test
    fun `deve ignorar avaliacao de limite que nao e exata`() {
        InfoUci.ler("info depth 20 seldepth 25 multipv 1 score cp 41 lowerbound nodes 9 pv e2e4") shouldBe null
        InfoUci.ler("info depth 20 seldepth 25 multipv 1 score cp 38 upperbound nodes 9 pv e2e4") shouldBe null
    }

    @Test
    fun `deve ignorar linhas sem analise completa`() {
        // currmove, texto livre, sem linha principal, sem avaliação e outra resposta
        InfoUci.ler("info depth 14 currmove e2e4 currmovenumber 1") shouldBe null
        InfoUci.ler("info string classical evaluation enabled") shouldBe null
        InfoUci.ler("info depth 1 score cp 10") shouldBe null
        InfoUci.ler("info depth 1 pv e2e4") shouldBe null
        InfoUci.ler("bestmove e2e4 ponder e7e5") shouldBe null
        InfoUci.ler("") shouldBe null
    }

    @Test
    fun `deve tolerar numero malformado`() {
        InfoUci.ler("info depth x score cp 10 pv e2e4") shouldBe null
        InfoUci.ler("info depth 3 score cp abc pv e2e4") shouldBe null
    }
}

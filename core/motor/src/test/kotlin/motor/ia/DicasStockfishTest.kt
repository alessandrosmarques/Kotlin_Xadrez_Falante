package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.FabricaFalsa
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.StockfishFalso
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.PedidoDeDica
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

/**
 * As dicas sobre o cliente UCI com o dublê do Stockfish (passo 41): o `searchmoves`, a
 * profundidade e o `MultiPV` do nível, e as linhas convertidas em lances legais.
 */
class DicasStockfishTest {
    private val configuracaoUci = ConfiguracaoUci(threads = 1, esperaDaResposta = 500.milliseconds)
    private val inicial = EstadoPartida.doHistorico()

    private fun fabrica(linhas: List<String>) =
        FabricaFalsa(criar = { reacao -> StockfishFalso(reacao, respostaAoGo = { linhas }) })

    private fun dicas(fabrica: FabricaFalsa) = DicasStockfish(ClienteUci(fabrica, Dispatchers.IO, configuracaoUci))

    @Test
    fun `deve pedir so os lances da peca com a profundidade do nivel`() =
        runBlocking<Unit> {
            val fabrica = fabrica(listOf("info depth 1 multipv 1 score cp 20 pv g1f3", "bestmove g1f3"))
            val doCavalo = GeradorLegal.lancesDa(inicial.posicao, requireNotNull(Casa.doNome("g1")))

            val linhas = dicas(fabrica).analisar(inicial, PedidoDeDica(doCavalo, 1, 1)).valorOuNull().orEmpty()

            val recebidos = fabrica.abertos.single().recebidos
            recebidos.single { it.startsWith("go") } shouldBe "go depth 1 searchmoves g1h3 g1f3"
            recebidos shouldContain "setoption name MultiPV value 1"
            linhas.single().lance.uci shouldBe "g1f3"
        }

    @Test
    fun `deve mandar searchmoves, depth e MultiPV e ler as tres linhas`() =
        runBlocking<Unit> {
            val fabrica =
                fabrica(
                    listOf(
                        "info depth 16 multipv 1 score cp 35 pv e2e4 e7e5 g1f3",
                        "info depth 16 multipv 2 score cp 30 pv d2d4 d7d5",
                        "info depth 16 multipv 3 score mate 4 pv c2c4",
                        "bestmove e2e4",
                    ),
                )
            val procurados = GeradorLegal.lances(inicial.posicao).filter { it.uci in setOf("e2e4", "d2d4", "c2c4") }

            val linhas = dicas(fabrica).analisar(inicial, PedidoDeDica(procurados, 16, 3)).valorOuNull().orEmpty()

            val recebidos = fabrica.abertos.single().recebidos
            recebidos shouldContain "setoption name MultiPV value 3"
            recebidos.single { it.startsWith("go") } shouldBe "go depth 16 searchmoves c2c4 d2d4 e2e4"
            linhas.map { it.lance.uci } shouldBe listOf("e2e4", "d2d4", "c2c4")
            linhas.map { it.avaliacao } shouldBe listOf(35, 30, 10_000)
            linhas.first().variante.map { it.uci } shouldBe listOf("e2e4", "e7e5", "g1f3")
        }

    @Test
    fun `deve cortar a variante no primeiro lance ilegal e descartar linha sem lance legal`() =
        runBlocking<Unit> {
            val fabrica =
                fabrica(
                    listOf(
                        "info depth 8 multipv 1 score cp 10 pv e2e4 e2e4 e7e5",
                        "info depth 8 multipv 2 score cp 5 pv e1e8",
                        "bestmove e2e4",
                    ),
                )

            val linhas = dicas(fabrica).analisar(inicial, PedidoDeDica(emptyList(), 8, 2)).valorOuNull().orEmpty()

            linhas.size shouldBe 1
            linhas.single().variante.map { it.uci } shouldBe listOf("e2e4")
            fabrica.abertos
                .single()
                .recebidos
                .single { it.startsWith("go") } shouldBe "go depth 8"
        }
}

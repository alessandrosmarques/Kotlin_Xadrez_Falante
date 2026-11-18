package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ConfiguracaoCpl
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.FabricaFalsa
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ReacaoAoGo
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.StockfishFalso
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

/**
 * Análise dos lances do jogador (CPL, passo 34) sobre o cliente UCI com o dublê do Stockfish: as
 * duas buscas, as opções de força total e o CPL do ponto de vista de quem jogou.
 */
class AnalisadorStockfishTest {
    private val configuracaoUci = ConfiguracaoUci(threads = 1, esperaDaResposta = 500.milliseconds)
    private val cpl =
        ConfiguracaoCpl(profundidadeInicial = 10, profundidadeMinima = 6, profundidadeMaxima = 14, tempoAlvoMs = 600)
    private val inicial = EstadoPartida.doHistorico()

    private fun analisador(fabrica: FabricaFalsa) =
        AnalisadorStockfish(
            ClienteUci(fabrica, Dispatchers.IO, configuracaoUci),
            cpl,
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )

    private fun lance(uci: String): Lance = GeradorLegal.lances(inicial.posicao).single { it.uci == uci }

    /** O melhor lance é e4 (+35); restrito a a3, a busca dá −40. */
    private val motorQueGostaDeE4 =
        FabricaFalsa(
            criar = { reacao ->
                StockfishFalso(reacao, respostaAoGo = { go ->
                    if ("searchmoves a2a3" in go) {
                        listOf("info depth 10 multipv 1 score cp -40 pv a2a3 e7e5", "bestmove a2a3")
                    } else {
                        listOf("info depth 10 multipv 1 score cp 35 pv e2e4 e7e5", "bestmove e2e4")
                    }
                })
            },
        )

    @Test
    fun `deve medir a perda do lance jogado com uma busca so dele`() =
        runBlocking<Unit> {
            val avaliacao = analisador(motorQueGostaDeE4).avaliar(inicial, lance("a2a3")).valorOuNull()

            avaliacao?.melhor shouldBe 35
            avaliacao?.jogado shouldBe -40
            avaliacao?.cpl shouldBe 75
            avaliacao?.melhorLance shouldBe "e2e4"
            avaliacao?.profundidade shouldBe 10
        }

    @Test
    fun `deve fazer uma busca so quando o jogador jogou o melhor lance`() =
        runBlocking<Unit> {
            val fabrica = motorQueGostaDeE4

            val avaliacao = analisador(fabrica).avaliar(inicial, lance("e2e4")).valorOuNull()

            avaliacao?.cpl shouldBe 0
            fabrica.abertos
                .single()
                .recebidos
                .count { it.startsWith("go") } shouldBe 1
        }

    @Test
    fun `deve buscar em forca total na profundidade da analise`() =
        runBlocking<Unit> {
            val fabrica = motorQueGostaDeE4

            analisador(fabrica).avaliar(inicial, lance("a2a3"))

            val recebidos = fabrica.abertos.single().recebidos
            recebidos.contains("go depth 10") shouldBe true
            recebidos.contains("go depth 10 searchmoves a2a3") shouldBe true
            recebidos.contains("setoption name UCI_LimitStrength value false") shouldBe true
            recebidos.contains("setoption name Skill Level value 20") shouldBe true
        }

    @Test
    fun `deve falhar com resposta invalida quando o motor nao manda avaliacao`() =
        runBlocking<Unit> {
            val semAnalise =
                FabricaFalsa(criar = { StockfishFalso(it, analises = emptyList(), bestmove = "bestmove e2e4") })

            val resultado = analisador(semAnalise).avaliar(inicial, lance("e2e4"))

            resultado shouldBe Resultado.Falha(FalhaDoMotor.RespostaInvalida)
        }

    @Test
    fun `deve avisar que nao respondeu quando o motor cai duas vezes`() =
        runBlocking<Unit> {
            val resultado = analisador(FabricaFalsa(ReacaoAoGo.MORRE)).avaliar(inicial, lance("e2e4"))

            resultado shouldBe Resultado.Falha(FalhaDoMotor.NaoRespondeu)
        }
}

package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoAdversario
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.FabricaFalsa
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ReacaoAoGo
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.StockfishFalso
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Adversário da IA (passo 33) sobre o cliente UCI com o dublê do Stockfish: o que vai ao motor e
 * como a resposta é conferida com as regras. Tempo real com `runBlocking<Unit>` (doc 15 §11).
 */
class AdversarioStockfishTest {
    private val configuracao =
        ConfiguracaoUci(threads = 1, esperaDaResposta = 500.milliseconds, folgaDoTempo = 200.milliseconds)
    private val nivel = NivelIa(4, "feiticeiro", ForcaIa.EloLimitado(2000), movetimeMs = 100, tempoMaximoMs = 1000)
    private val jogarLance = JogarLance()

    private fun adversario(fabrica: FabricaFalsa) =
        AdversarioStockfish(
            ClienteUci(fabrica, Dispatchers.IO, configuracao),
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )

    private fun EstadoPartida.com(uci: String): EstadoPartida = requireNotNull(jogarLance(this, uci).valorOuNull())

    private fun respondendo(bestmove: String) =
        FabricaFalsa(criar = { StockfishFalso(it, analises = emptyList(), bestmove = bestmove) })

    @Test
    fun `deve devolver o lance legal que o motor escolheu`() =
        runBlocking<Unit> {
            val estado = EstadoPartida.doHistorico()

            val lance = adversario(respondendo("bestmove g1f3")).escolherLance(estado, nivel).valorOuNull()

            lance?.uci shouldBe "g1f3"
        }

    @Test
    fun `deve mandar o FEN reescrito pelas regras e os lances da partida com as opcoes do nivel`() =
        runBlocking<Unit> {
            // Dado: uma partida com dois lances
            val estado = EstadoPartida.doHistorico().com("e2e4").com("e7e5")
            val fabrica = respondendo("bestmove g1f3")

            // Quando
            adversario(fabrica).escolherLance(estado, nivel)

            // Então
            val recebidos = fabrica.abertos.single().recebidos
            recebidos.contains("position fen ${Fen.escrever(estado.inicial)} moves e2e4 e7e5") shouldBe true
            recebidos.contains("go movetime 100") shouldBe true
            recebidos.contains("setoption name UCI_Elo value 2000") shouldBe true
        }

    @Test
    fun `deve recusar um bestmove que nao e legal na posicao`() =
        runBlocking<Unit> {
            val resultado = adversario(respondendo("bestmove e2e5")).escolherLance(EstadoPartida.doHistorico(), nivel)

            resultado shouldBe Resultado.Falha(FalhaDoAdversario.LanceInvalido)
        }

    @Test
    fun `deve tratar bestmove none como lance invalido`() =
        runBlocking<Unit> {
            val resultado = adversario(respondendo("bestmove (none)")).escolherLance(EstadoPartida.doHistorico(), nivel)

            resultado shouldBe Resultado.Falha(FalhaDoAdversario.LanceInvalido)
        }

    @Test
    fun `deve avisar que nao respondeu quando o motor cai duas vezes`() =
        runBlocking<Unit> {
            val resultado = adversario(FabricaFalsa(ReacaoAoGo.MORRE)).escolherLance(EstadoPartida.doHistorico(), nivel)

            resultado shouldBe Resultado.Falha(FalhaDoAdversario.NaoRespondeu)
        }

    @Test
    fun `deve avisar que o motor esta indisponivel quando o binario nao executa`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(falharAoAbrir = true)

            val resultado = adversario(fabrica).escolherLance(EstadoPartida.doHistorico(), nivel)

            resultado shouldBe Resultado.Falha(FalhaDoAdversario.Indisponivel)
        }

    @Test
    fun `deve encerrar o processo ao liberar`() =
        runBlocking<Unit> {
            // Dado: o processo aberto por uma consulta
            val fabrica = respondendo("bestmove e2e4")
            val adversario = adversario(fabrica)
            adversario.escolherLance(EstadoPartida.doHistorico(), nivel)

            // Quando
            adversario.liberar()

            // Então: o quit chega ao processo em segundo plano
            withTimeout(2.seconds) {
                while (fabrica.abertos.single().vivo) delay(5.milliseconds)
            }
            fabrica.abertos
                .single()
                .recebidos
                .last() shouldBe "quit"
        }
}

package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Cliente UCI contra o [StockfishFalso] (passo 31): fila, prazos, `stop` no cancelamento e
 * reinício quando o processo cai ou trava. Os mesmos casos com o Stockfish de verdade estão no
 * `ClienteUciStockfishTest`, no aparelho.
 *
 * Usa `runBlocking` e tempo real, não `runTest`: o dublê responde em outra thread, e o tempo
 * virtual faria os prazos vencerem antes da resposta.
 */
class ClienteUciTest {
    // Prazos curtos para os testes de trava não demorarem
    private val configuracao =
        ConfiguracaoUci(
            threads = 1,
            esperaDaResposta = 500.milliseconds,
            folgaDoTempo = 200.milliseconds,
            prazoPadrao = 2.seconds,
            esperaDoStop = 300.milliseconds,
        )
    private val umLance = ConsultaUci(fen = PosicoesConhecidas.INICIAL, limite = LimiteBusca.TempoFixo(100))
    private val semFim = ConsultaUci(fen = PosicoesConhecidas.INICIAL, limite = LimiteBusca.Infinita)

    private fun cliente(fabrica: FabricaFalsa) = ClienteUci(fabrica, Dispatchers.IO, configuracao)

    @Test
    fun `deve apertar as maos antes da primeira consulta`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa()

            cliente(fabrica).iniciar() shouldBe Resultado.Sucesso(Unit)

            fabrica.abertos.single().recebidos shouldBe
                listOf("uci", "setoption name Threads value 1", "setoption name Hash value 16", "isready")
        }

    @Test
    fun `deve mandar a posicao e o go e devolver o bestmove com a analise`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa()
            val consulta = umLance.copy(lances = listOf("e2e4"), lancesProcurados = listOf("e7e5", "c7c5"))

            val resultado = cliente(fabrica).buscar(consulta).valorOuNull()

            resultado?.melhorLance shouldBe "e2e4"
            resultado?.ponder shouldBe "e7e5"
            resultado?.interrompida shouldBe false
            resultado?.linhas?.single()?.avaliacao shouldBe Avaliacao.Centipeoes(20)
            fabrica.abertos
                .single()
                .recebidos
                .takeLast(2) shouldBe
                listOf(
                    "position fen ${PosicoesConhecidas.INICIAL} moves e2e4",
                    "go movetime 100 searchmoves e7e5 c7c5",
                )
        }

    @Test
    fun `deve devolver a ultima analise de cada linha em ordem de multipv`() =
        runBlocking<Unit> {
            val analises =
                listOf(
                    "info depth 5 multipv 1 score cp 30 pv e2e4",
                    "info depth 5 multipv 2 score cp 10 pv d2d4",
                    "info depth 6 multipv 1 score cp 25 pv g1f3",
                )
            val fabrica = FabricaFalsa(criar = { StockfishFalso(it, analises = analises) })
            val recebidas = mutableListOf<InfoUci>()

            val linhas = cliente(fabrica).buscar(umLance) { recebidas += it }.valorOuNull()?.linhas

            linhas?.map { it.variante.first() } shouldBe listOf("g1f3", "d2d4")
            recebidas shouldHaveSize 3
        }

    @Test
    fun `deve devolver lance nulo quando a posicao nao tem lance`() =
        runBlocking<Unit> {
            val semLance = { reacao: ReacaoAoGo -> StockfishFalso(reacao, emptyList(), bestmove = "bestmove (none)") }
            val fabrica = FabricaFalsa(criar = semLance)

            val resultado = cliente(fabrica).buscar(umLance).valorOuNull()

            resultado?.melhorLance shouldBe null
            resultado?.ponder shouldBe null
        }

    @Test
    fun `deve mandar cada opcao so quando o valor muda`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa()
            val cliente = cliente(fabrica)

            cliente.buscar(umLance.copy(opcoes = mapOf("MultiPV" to "3", "Skill Level" to "5")))
            cliente.buscar(umLance.copy(opcoes = mapOf("MultiPV" to "3", "Skill Level" to "8")))

            val opcoes =
                fabrica.abertos
                    .single()
                    .recebidos
                    .filter { it.startsWith("setoption") }
                    .drop(2)
            opcoes shouldBe
                listOf(
                    "setoption name MultiPV value 3",
                    "setoption name Skill Level value 5",
                    "setoption name Skill Level value 8",
                )
        }

    @Test
    fun `deve mandar stop e devolver o resultado parcial quando o prazo acaba`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.PENSA_ATE_O_STOP)

            val resultado = cliente(fabrica).buscar(semFim.copy(prazo = 100.milliseconds)).valorOuNull()

            resultado?.interrompida shouldBe true
            resultado?.melhorLance shouldBe "e2e4"
            resultado?.linhas?.single()?.variante shouldBe listOf("e2e4", "e7e5")
            fabrica.abertos
                .single()
                .recebidos
                .takeLast(2) shouldBe listOf("go infinite", "stop")
        }

    @Test
    fun `deve mandar stop e seguir no mesmo processo quando a busca e cancelada`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.PENSA_ATE_O_STOP)
            val cliente = cliente(fabrica)
            val busca = launch { cliente.buscar(semFim) }
            aguardar {
                fabrica.abertos
                    .firstOrNull()
                    ?.recebidos
                    ?.contains("go infinite") == true
            }

            busca.cancelAndJoin()
            val seguinte = cliente.buscar(semFim.copy(prazo = 50.milliseconds))

            fabrica.abertos
                .single()
                .recebidos
                .filter { it == "go infinite" || it == "stop" } shouldBe
                listOf("go infinite", "stop", "go infinite", "stop")
            seguinte.shouldBeInstanceOf<Resultado.Sucesso<ResultadoBusca>>()
        }

    @Test
    fun `deve reiniciar e repetir a consulta quando o processo morre durante a analise`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.PENSA_ATE_O_STOP, ReacaoAoGo.RESPONDE)
            val cliente = cliente(fabrica)
            val busca = async { cliente.buscar(umLance) }
            aguardar {
                fabrica.abertos
                    .firstOrNull()
                    ?.recebidos
                    ?.any { it.startsWith("go") } == true
            }

            fabrica.abertos.first().morrer()
            val resultado = busca.await()

            resultado.valorOuNull()?.melhorLance shouldBe "e2e4"
            fabrica.abertos shouldHaveSize 2
            fabrica.abertos.last().recebidos shouldContainInOrder listOf("uci", "isready", "go movetime 100")
        }

    @Test
    fun `deve falhar com Caiu quando o processo morre de novo depois de reiniciado`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.MORRE)

            val resultado = cliente(fabrica).buscar(umLance)

            resultado shouldBe Resultado.Falha(ErroMotor.Caiu)
            fabrica.abertos shouldHaveSize 2
        }

    @Test
    fun `deve destruir e reiniciar quando o motor trava e nem responde ao stop`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.TRAVA, ReacaoAoGo.RESPONDE)

            val resultado = cliente(fabrica).buscar(umLance)

            resultado.valorOuNull()?.melhorLance shouldBe "e2e4"
            fabrica.abertos
                .first()
                .recebidos
                .last() shouldBe "stop"
            fabrica.abertos.first().vivo shouldBe false
        }

    @Test
    fun `deve falhar com NaoResponde quando o motor trava de novo depois de reiniciado`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.TRAVA)

            val resultado = cliente(fabrica).buscar(umLance)

            resultado shouldBe Resultado.Falha(ErroMotor.NaoResponde)
            fabrica.abertos shouldHaveSize 2
        }

    @Test
    fun `deve trocar o processo quando a busca cancelada fica sem resposta ao stop`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.TRAVA, ReacaoAoGo.RESPONDE)
            val cliente = cliente(fabrica)
            val busca = launch { cliente.buscar(semFim) }
            aguardar {
                fabrica.abertos
                    .firstOrNull()
                    ?.recebidos
                    ?.contains("go infinite") == true
            }

            busca.cancelAndJoin()
            val seguinte = cliente.buscar(umLance)

            seguinte.valorOuNull()?.melhorLance shouldBe "e2e4"
            fabrica.abertos shouldHaveSize 2
            fabrica.abertos.first().vivo shouldBe false
        }

    @Test
    fun `deve falhar com NaoIniciou quando o binario nao executa`() =
        runBlocking<Unit> {
            val resultado = cliente(FabricaFalsa(falharAoAbrir = true)).buscar(umLance)

            resultado shouldBe Resultado.Falha(ErroMotor.NaoIniciou("error=2, No such file or directory"))
        }

    @Test
    fun `deve atender uma consulta por vez`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa(ReacaoAoGo.PENSA_ATE_O_STOP)
            val cliente = cliente(fabrica)
            val primeira = launch { cliente.buscar(semFim) }
            aguardar {
                fabrica.abertos
                    .firstOrNull()
                    ?.recebidos
                    ?.contains("go infinite") == true
            }
            val curta = semFim.copy(prazo = 50.milliseconds)
            val segunda = async(start = CoroutineStart.UNDISPATCHED) { cliente.buscar(curta) }

            delay(100.milliseconds)
            val gosAntes =
                fabrica.abertos
                    .single()
                    .recebidos
                    .count { it.startsWith("go") }
            primeira.cancelAndJoin()

            gosAntes shouldBe 1
            segunda.await().valorOuNull()?.interrompida shouldBe true
            fabrica.abertos
                .single()
                .recebidos
                .count { it.startsWith("go") } shouldBe 2
        }

    @Test
    fun `deve mandar quit ao encerrar e abrir outro processo na consulta seguinte`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa()
            val cliente = cliente(fabrica)
            cliente.iniciar()

            cliente.encerrar()
            cliente.buscar(umLance)

            fabrica.abertos
                .first()
                .recebidos
                .last() shouldBe "quit"
            fabrica.abertos.first().vivo shouldBe false
            fabrica.abertos shouldHaveSize 2
        }

    @Test
    fun `deve mandar ucinewgame e sincronizar na nova partida`() =
        runBlocking<Unit> {
            val fabrica = FabricaFalsa()
            val cliente = cliente(fabrica)
            cliente.iniciar()

            cliente.novaPartida() shouldBe Resultado.Sucesso(Unit)

            fabrica.abertos
                .single()
                .recebidos
                .takeLast(2) shouldBe listOf("ucinewgame", "isready")
        }

    /** Espera a [condicao] valer, sem dormir à toa (o dublê responde em outra thread). */
    private suspend fun aguardar(condicao: () -> Boolean) {
        withTimeout(2.seconds) {
            while (!condicao()) delay(5.milliseconds)
        }
    }
}

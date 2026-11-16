package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.motor.ExecutavelStockfish
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Posição inicial. */
private const val INICIAL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

/** Brancas dão mate em 1 com Dh5xf7 (posição do mate do pastor, um lance antes). */
private const val MATE_EM_UM = "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4"

/** Lance UCI de quem joga, como o Stockfish manda no `bestmove`. */
private val LANCE_UCI = Regex("[a-h][1-8][a-h][1-8][qrbn]?")

/**
 * O [ClienteUci] com o Stockfish de verdade (passo 31): critério de pronto do plano, matar o
 * processo durante a análise e cancelar a busca. Roda à mão, com o emulador ligado (fora do
 * CI): `.\gradlew.bat :core:motor:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class ClienteUciStockfishTest {
    private val executavel = ExecutavelStockfish(InstrumentationRegistry.getInstrumentation().targetContext)

    /** Processos abertos pelo cliente, para o teste poder matá-los de fora. */
    private val processos = CopyOnWriteArrayList<Process>()
    private val fabrica = FabricaProcessoUci { ProcessoDoSistema(executavel.iniciar().also { processos += it }) }
    private val cliente = ClienteUci(fabrica, Dispatchers.IO)

    @After
    fun encerrar() {
        runBlocking { cliente.encerrar() }
        processos.forEach { it.destroy() }
    }

    @Test
    fun deveJogarUmLanceDaPosicaoInicial() =
        runBlocking<Unit> {
            val resultado = cliente.buscar(ConsultaUci(fen = INICIAL, limite = LimiteBusca.TempoFixo(300)))

            val busca = sucesso(resultado)
            assertTrue("bestmove: ${busca.melhorLance}", LANCE_UCI.matches(busca.melhorLance.orEmpty()))
            assertTrue(busca.linhas.isNotEmpty())
        }

    @Test
    fun deveAcharOMateEmUm() =
        runBlocking<Unit> {
            val busca = sucesso(cliente.buscar(ConsultaUci(fen = MATE_EM_UM, limite = LimiteBusca.Profundidade(6))))

            assertEquals("h5f7", busca.melhorLance)
            assertEquals(Avaliacao.Mate(1), busca.linhas.first().avaliacao)
        }

    @Test
    fun deveDevolverTresLinhasComMultiPv() =
        runBlocking<Unit> {
            val consulta =
                ConsultaUci(
                    fen = INICIAL,
                    limite = LimiteBusca.Profundidade(8),
                    opcoes =
                        mapOf("MultiPV" to "3"),
                )

            val busca = sucesso(cliente.buscar(consulta))

            assertEquals(listOf(1, 2, 3), busca.linhas.map { it.multipv })
            assertEquals(
                3,
                busca.linhas
                    .map { it.variante.first() }
                    .distinct()
                    .size,
            )
        }

    @Test
    fun deveReiniciarERepetirQuandoOProcessoMorreDuranteAAnalise() =
        runBlocking<Unit> {
            val primeiraAnalise = CompletableDeferred<Unit>()
            val consulta = ConsultaUci(fen = INICIAL, limite = LimiteBusca.Profundidade(12))

            val busca = async { cliente.buscar(consulta) { primeiraAnalise.complete(Unit) } }
            withTimeout(10.seconds) { primeiraAnalise.await() }
            processos.first().destroy()
            val resultado = withTimeout(30.seconds) { busca.await() }

            assertNotNull(sucesso(resultado).melhorLance)
            assertEquals("um processo novo substituiu o morto", 2, processos.size)
            assertTrue(processos.first().waitFor(1, java.util.concurrent.TimeUnit.SECONDS))
        }

    @Test
    fun deveCancelarABuscaComStopESeguirNoMesmoProcesso() =
        runBlocking<Unit> {
            val analisando = CompletableDeferred<Unit>()
            val semFim = ConsultaUci(fen = INICIAL, limite = LimiteBusca.Infinita)
            val busca = launch { cliente.buscar(semFim) { analisando.complete(Unit) } }
            withTimeout(10.seconds) { analisando.await() }

            val inicio = TimeSource.Monotonic.markNow()
            busca.cancelAndJoin()
            val tempoDoCancelamento = inicio.elapsedNow()
            val seguinte = cliente.buscar(ConsultaUci(fen = INICIAL, limite = LimiteBusca.Profundidade(6)))

            assertTrue("cancelar levou $tempoDoCancelamento", tempoDoCancelamento < 1.seconds)
            assertNotNull(sucesso(seguinte).melhorLance)
            assertEquals("o mesmo processo atendeu a consulta seguinte", 1, processos.size)
        }

    @Test
    fun deveDevolverOMelhorLanceParcialQuandoOPrazoAcaba() =
        runBlocking<Unit> {
            val consulta = ConsultaUci(fen = INICIAL, limite = LimiteBusca.Infinita, prazo = 500.milliseconds)
            // Aquecimento: no APK de teste (depurável) a primeira busca carrega e interpreta as
            // classes do caminho todo; medido no Pixel_7, isso somava ~0,5 s à primeira consulta
            sucesso(cliente.buscar(ConsultaUci(fen = INICIAL, limite = LimiteBusca.Profundidade(4))))

            val inicio = TimeSource.Monotonic.markNow()
            val busca = sucesso(cliente.buscar(consulta))
            val tempo = inicio.elapsedNow()

            assertTrue(busca.interrompida)
            assertTrue("bestmove: ${busca.melhorLance}", LANCE_UCI.matches(busca.melhorLance.orEmpty()))
            // Prazo de 500 ms mais a ida e volta do stop (~10 ms no emulador) e a sincronia inicial
            assertTrue("levou $tempo", tempo < 700.milliseconds)
        }

    private fun sucesso(resultado: Resultado<ResultadoBusca, ErroMotor>): ResultadoBusca =
        when (resultado) {
            is Resultado.Sucesso -> resultado.valor
            is Resultado.Falha -> throw AssertionError(resultado.erro.mensagem)
        }
}

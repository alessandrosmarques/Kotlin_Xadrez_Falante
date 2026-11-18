package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.motor.ExecutavelStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random
import kotlin.time.TimeSource

private const val ETIQUETA = "CplStockfish"

/** Lances do jogador analisados no teste; quando uma partida acaba, começa outra. */
private const val LANCES_DO_JOGADOR = 30

/** O critério do passo 34: menos de 1 s por análise, em média. */
private const val MEDIA_MAXIMA_MS = 1_000.0

/** Hash do processo de análise, como no `ModuloMotor`. */
private const val HASH_DA_ANALISE_MB = 16

/**
 * Passo 34, "o CPL é calculado em menos de 1 s, em média, no emulador, sem atrasar a resposta da
 * IA", com o Stockfish real e os dois processos do app (ADR-011): o jogador (brancas, lances legais
 * sorteados) joga contra o Arquimago, o nível que mais usa o motor, e cada lance dele é analisado
 * **ao mesmo tempo** em que o computador pensa na resposta. Mede a análise (média abaixo de 1 s) e
 * o lance do computador (dentro do teto do nível, RNF-04).
 *
 * Roda à mão, com o emulador ligado: `.\gradlew.bat :core:motor:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class CplStockfishTest {
    private val executavel = ExecutavelStockfish(InstrumentationRegistry.getInstrumentation().targetContext)
    private val balanceamento = (CarregadorDeBalanceamento.doRecurso() as Resultado.Sucesso).valor
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val clienteDoJogo = ClienteUci(executavel, Dispatchers.IO)
    private val clienteDaAnalise =
        ClienteUci(executavel, Dispatchers.IO, ConfiguracaoUci(threads = 1, hashMb = HASH_DA_ANALISE_MB))
    private val adversario = AdversarioStockfish(clienteDoJogo, escopo)
    private val analisador = AnalisadorStockfish(clienteDaAnalise, balanceamento.cpl, escopo)
    private val jogarLance = JogarLance()

    @After
    fun encerrar() {
        runBlocking {
            clienteDoJogo.encerrar()
            clienteDaAnalise.encerrar()
        }
    }

    @Test
    fun deveAnalisarEmMenosDeUmSegundoSemAtrasarOArquimago() =
        runBlocking<Unit> {
            val arquimago = balanceamento.niveisIa.last()
            // Aquecimento: a primeira busca do APK depurável é mais lenta (passo 31)
            clienteDoJogo.iniciar()
            clienteDaAnalise.iniciar()
            val sorteio = Random(SEMENTE)
            var estado = EstadoPartida.doHistorico()
            val analises = mutableListOf<Long>()
            val lancesDaIa = mutableListOf<Long>()

            while (analises.size < LANCES_DO_JOGADOR) {
                // O jogador sorteado perde depressa: uma partida nova até juntar as análises
                if (estado.acabou) estado = EstadoPartida.doHistorico()
                val antes = estado
                val legais = GeradorLegal.lances(antes.posicao)
                val lance = legais[sorteio.nextInt(legais.size)]
                estado = requireNotNull(jogarLance(antes, lance).valorOuNull())
                if (estado.acabou) continue
                val depois = estado
                // O jogador jogou: análise e resposta do computador ao mesmo tempo, como no app
                val analise = async { analisador.avaliar(antes, lance) }
                val inicioDaIa = TimeSource.Monotonic.markNow()
                val resposta = (adversario.escolherLance(depois, arquimago) as Resultado.Sucesso).valor
                lancesDaIa += inicioDaIa.elapsedNow().inWholeMilliseconds
                val avaliacao = (analise.await() as Resultado.Sucesso).valor
                analises += avaliacao.duracaoMs
                Log.i(
                    ETIQUETA,
                    "${lance.uci}: CPL ${avaliacao.cpl}, profundidade ${avaliacao.profundidade}, ${avaliacao.duracaoMs} ms",
                )
                estado = requireNotNull(jogarLance(depois, resposta).valorOuNull())
            }

            val media = analises.average()
            Log.i(
                ETIQUETA,
                "análises: ${analises.size}, média ${media.toLong()} ms, máximo ${analises.max()} ms; " +
                    "Arquimago: média ${lancesDaIa.average().toLong()} ms, máximo ${lancesDaIa.max()} ms",
            )
            assertTrue("análise média de ${media.toLong()} ms", media < MEDIA_MAXIMA_MS)
            assertTrue(
                "Arquimago passou do teto (${arquimago.tempoMaximoMs} ms): $lancesDaIa",
                lancesDaIa.all { it <= arquimago.tempoMaximoMs },
            )
        }

    private companion object {
        const val SEMENTE = 34L
    }
}

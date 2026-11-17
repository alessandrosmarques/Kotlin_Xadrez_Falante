package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.motor.ExecutavelStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConsultaUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.LimiteBusca
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.TimeSource

/** Posições de abertura, meio-jogo e final, para o tempo não depender de uma posição só. */
private val POSICOES =
    listOf(
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
        // Kiwipete: muitas capturas e roques
        "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
        // Meio-jogo de Gambito da Dama recusado
        "r1bq1rk1/pp2bppp/2n1pn2/2pp4/2PP4/2N1PN2/PP2BPPP/R1BQ1RK1 w - - 0 8",
        // Final de torres
        "8/5pk1/6p1/1R6/7P/r5P1/5PK1/8 b - - 0 40",
    )

/**
 * Cada nível da IA joga dentro do seu teto de tempo (passo 32, RNF-04): até 0,5 s nos níveis 1 a
 * 3 e 2 s no máximo, com o Stockfish real e a configuração padrão do cliente. Roda à mão, com o
 * emulador ligado: `.\gradlew.bat :core:motor:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class NiveisIaStockfishTest {
    private val executavel = ExecutavelStockfish(InstrumentationRegistry.getInstrumentation().targetContext)
    private val cliente = ClienteUci(executavel, Dispatchers.IO)
    private val niveis = (CarregadorDeBalanceamento.doRecurso() as Resultado.Sucesso).valor.niveisIa

    @After
    fun encerrar() {
        runBlocking { cliente.encerrar() }
    }

    @Test
    fun cadaNivelDeveJogarUmLanceLegalDentroDoTeto() =
        runBlocking<Unit> {
            // Aquecimento: a primeira busca do APK depurável leva ~0,5 s a mais (passo 31)
            cliente.buscar(ConsultaUci(fen = POSICOES.first(), limite = LimiteBusca.Profundidade(4)))
            val estouros = mutableListOf<String>()

            niveis.forEach { nivel ->
                val tempos =
                    POSICOES.map { fen ->
                        val inicio = TimeSource.Monotonic.markNow()
                        val resultado = cliente.buscar(consultaDoNivel(nivel, fen))
                        val tempo = inicio.elapsedNow().inWholeMilliseconds
                        val lance = (resultado as? Resultado.Sucesso)?.valor?.melhorLance
                        val legais = GeradorLegal.lances((Fen.ler(fen) as Resultado.Sucesso).valor).map { it.uci }
                        assertTrue("${nivel.id} em $fen: $resultado", lance in legais)
                        tempo
                    }
                Log.i("NiveisIa", "${nivel.numero} ${nivel.id}: movetime ${nivel.movetimeMs} ms, medido $tempos ms")
                if (tempos.max() > nivel.tempoMaximoMs) {
                    estouros += "${nivel.id}: ${tempos.max()} ms > ${nivel.tempoMaximoMs} ms"
                }
            }

            assertTrue("acima do teto: $estouros", estouros.isEmpty())
        }
}

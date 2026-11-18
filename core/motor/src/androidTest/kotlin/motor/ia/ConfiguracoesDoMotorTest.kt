package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import android.os.Process
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.motor.ExecutavelStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConsultaUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.LimiteBusca
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

private const val ETIQUETA = "ConfiguracoesDoMotor"

/** Tempo do Arquimago, o nível que mais pensa (doc 07 §4). */
private const val MOVETIME_MS = 1_800L

/** Ticks do relógio do kernel por segundo (`CLK_TCK`), 100 no Android. */
private const val TICKS_POR_SEGUNDO = 100.0
private const val KB_POR_MB = 1024.0

/** Threads e hash (MB) comparados: o atual do jogo (2/32), o da análise (1/16) e vizinhos. */
private val CONFIGURACOES = listOf(1 to 16, 1 to 32, 2 to 16, 2 to 32, 2 to 64)

/** Abertura, meio-jogo tático, meio-jogo posicional e finais (as do `NiveisIaStockfishTest` e mais duas). */
private val POSICOES =
    listOf(
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
        "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
        "r1bq1rk1/pp2bppp/2n1pn2/2pp4/2PP4/2N1PN2/PP2BPPP/R1BQ1RK1 w - - 0 8",
        "r2qkb1r/pp2pppp/2n2n2/3p1b2/3P4/2N1PN2/PP3PPP/R1BQKB1R w KQkq - 2 7",
        "8/5pk1/6p1/1R6/7P/r5P1/5PK1/8 b - - 0 40",
        "8/8/4k3/3p4/3P4/4K3/8/8 w - - 0 50",
    )

/**
 * Passo 35: compara `Threads` e `Hash` do Stockfish no tempo do Arquimago (1,8 s), em força total,
 * nas mesmas posições: profundidade alcançada, nós, CPU por lance e pico de memória do processo.
 * Base para escolher a configuração dos dois processos do app (doc 07 §3, ADR-011).
 *
 * Só roda pedido (cerca de 1 min): `.\gradlew.bat :core:motor:connectedDebugAndroidTest
 * "-Pandroid.testInstrumentationRunnerArguments.class=io.github.alessandrosmarques.xadrezbruxo.motor.ia.ConfiguracoesDoMotorTest"
 * "-Pandroid.testInstrumentationRunnerArguments.medicao=true"`. O resultado sai no logcat.
 */
@RunWith(AndroidJUnit4::class)
class ConfiguracoesDoMotorTest {
    private val executavel = ExecutavelStockfish(InstrumentationRegistry.getInstrumentation().targetContext)

    /** Registra a comparação no logcat; não tem limite a conferir, a escolha fica no doc 07. */
    @Test
    fun deveCompararThreadsEHashNoTempoDoArquimago() =
        runBlocking<Unit> {
            assumeTrue("só com medicao=true", InstrumentationRegistry.getArguments().getString("medicao") == "true")
            for ((threads, hash) in CONFIGURACOES) medir(threads, hash)
        }

    private suspend fun medir(
        threads: Int,
        hash: Int,
    ) {
        val antes = filhosDoStockfish()
        val cliente = ClienteUci(executavel, Dispatchers.IO, ConfiguracaoUci(threads = threads, hashMb = hash))
        try {
            cliente.iniciar()
            val pid = (filhosDoStockfish() - antes).single()
            val cpuAntes = ticks(pid)
            val profundidades = mutableListOf<Int>()
            val nos = mutableListOf<Long>()
            for (fen in POSICOES) {
                val consulta =
                    ConsultaUci(
                        fen = fen,
                        limite = LimiteBusca.TempoFixo(MOVETIME_MS),
                        opcoes = opcoesDeForca(ForcaIa.Total),
                    )
                val linha = (cliente.buscar(consulta) as Resultado.Sucesso).valor.linhas.first()
                profundidades += linha.profundidade
                nos += linha.nos ?: 0
            }
            val cpuPorLance = (ticks(pid) - cpuAntes) / TICKS_POR_SEGUNDO / POSICOES.size
            Log.i(
                ETIQUETA,
                "Threads $threads, Hash $hash MB: profundidade média ${"%.1f".format(profundidades.average())} " +
                    "$profundidades, nós ${nos.average().toLong() / 1_000} mil, CPU ${"%.2f".format(
                        cpuPorLance,
                    )} s/lance, " +
                    "pico de RSS ${"%.0f".format(picoKb(pid) / KB_POR_MB)} MB",
            )
        } finally {
            cliente.encerrar()
        }
    }

    /** Os processos `libstockfish.so` filhos deste processo de teste. */
    private fun filhosDoStockfish(): Set<Int> =
        File("/proc")
            .listFiles()
            .orEmpty()
            .mapNotNull { it.name.toIntOrNull() }
            .filter { pid ->
                val stat = runCatching { File("/proc/$pid/stat").readText() }.getOrDefault("")
                "(libstockfish.so)" in stat && campos(stat)[PPID] == Process.myPid().toString()
            }.toSet()

    private fun campos(stat: String): List<String> = stat.substringAfterLast(')').trim().split(' ')

    private fun ticks(pid: Int): Long {
        val campos = campos(File("/proc/$pid/stat").readText())
        return campos[UTIME].toLong() + campos[STIME].toLong()
    }

    private fun picoKb(pid: Int): Long =
        File("/proc/$pid/status")
            .readLines()
            .first { it.startsWith("VmHWM:") }
            .filter(Char::isDigit)
            .toLong()

    private companion object {
        // Índices depois do ")" em /proc/<pid>/stat: ppid é o campo 4, utime o 14 e stime o 15
        const val PPID = 1
        const val UTIME = 11
        const val STIME = 12
    }
}

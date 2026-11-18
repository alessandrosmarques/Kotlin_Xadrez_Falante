package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

private const val ETIQUETA = "Medicao"

/** "Uma partida de 40 lances" (passo 35): lances do jogador; se a partida acaba antes, começa outra. */
private const val LANCES_DO_JOGADOR = 40

/** De quantas em quantas respostas do computador a memória do app é lida (o `dumpsys` é lento). */
private const val AMOSTRA_DE_MEMORIA = 5

/** Ticks do relógio do kernel por segundo (`CLK_TCK`), 100 no Android. */
private const val TICKS_POR_SEGUNDO = 100.0

private const val KB_POR_MB = 1024.0
private const val PORCENTAGEM = 100

/** Colunas da linha do `ps -o PID,PPID,NAME`. */
private const val COLUNAS_DO_PS = 3

/** O que a partida produziu: lances, partidas jogadas, respostas do computador e o maior PSS do app. */
private class Jogo(
    val lances: Int,
    val partidas: Int,
    val respostasMs: List<Long>,
    val maiorPssKb: Long,
)

/**
 * Passo 35: mede CPU, memória e bateria de uma partida de 40 lances contra o Arquimago, o nível que
 * mais usa o motor, com o app inteiro: a tela, o processo do jogo e o da análise (ADR-011). O
 * jogador automático ([JogadorNaTela]) faz as brancas; se a partida acaba antes dos 40 lances,
 * começa outra na mesma tela, com os mesmos processos.
 *
 * Medidas, tiradas pelo shell como o `adb` faria:
 * - CPU: `utime + stime` de `/proc/<pid>/stat` do app e de cada processo do motor;
 * - memória: maior PSS do app (`dumpsys meminfo`) e pico de RSS de cada motor (`VmHWM`);
 * - bateria: estimativa do `batterystats` para o app, com a bateria "desligada da tomada"
 *   (`dumpsys battery unplug`). No emulador é o modelo de consumo do Android, não uma bateria real;
 * - resposta do computador vista na tela (granularidade de 100 ms da leitura).
 *
 * Demora alguns minutos e mexe no estado da bateria do emulador, por isso só roda pedido:
 * `.\gradlew.bat :e2e:connectedDebugAndroidTest` com os argumentos `class` (esta classe) e
 * `medicao=true`; o comando completo está no doc 09.
 * O resultado sai no logcat com a etiqueta `Medicao` e vai para o doc 07.
 */
@RunWith(AndroidJUnit4::class)
class MedicaoDaPartidaTest {
    private val dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val app = AppNaTela(dispositivo, contexto)

    /** Começa sem partida gravada. */
    @Before
    fun comecarDoZero() {
        dispositivo.executeShellCommand("pm clear $PACOTE")
    }

    /** Devolve a bateria do emulador ao normal (na tomada), mesmo se o teste falhar. */
    @After
    fun religarBateria() {
        dispositivo.executeShellCommand("dumpsys battery reset")
    }

    /** Critério do passo 35: os números da partida, registrados no doc 07. */
    @Test
    fun deveMedirUmaPartidaDe40LancesContraOArquimago() {
        assumeTrue("só com medicao=true", InstrumentationRegistry.getArguments().getString("medicao") == "true")
        app.abrir(limparTarefa = true)
        app.clicarNoTexto("Contra a IA")
        app.clicarNoTexto("Arquimago")
        app.clicarNoTexto("Nova partida")
        val pidDoApp = shell("pidof $PACOTE").trim()
        shell("dumpsys battery unplug")
        shell("dumpsys batterystats --reset")
        val cpuDoAppAntes = ticks(pidDoApp)
        val inicio = SystemClock.elapsedRealtime()

        val jogo = jogar40Lances(pidDoApp)

        val segundos = (SystemClock.elapsedRealtime() - inicio) / MS_POR_SEGUNDO.toDouble()
        val cpuDoApp = (ticks(pidDoApp) - cpuDoAppAntes) / TICKS_POR_SEGUNDO
        val motores = processosDoMotor(pidDoApp).map { pid -> Triple(pid, ticks(pid) / TICKS_POR_SEGUNDO, picoKb(pid)) }
        registrar(jogo, segundos, cpuDoApp, motores, consumoEstimadoMah(pidDoApp))
    }

    /** Joga 40 lances do jogador; partida que acaba antes dá lugar a outra na mesma tela (mesmos motores). */
    private fun jogar40Lances(pidDoApp: String): Jogo {
        val respostas = mutableListOf<Long>()
        var maiorPssKb = pssKb(pidDoApp)
        val jogador = JogadorNaTela(dispositivo, app, Random(SEMENTE))
        var feitos = 0
        var partidas = 1
        while (feitos < LANCES_DO_JOGADOR) {
            feitos +=
                jogador.jogar(limite = LANCES_DO_JOGADOR - feitos) { ms ->
                    respostas += ms
                    if (respostas.size % AMOSTRA_DE_MEMORIA == 0) maiorPssKb = maxOf(maiorPssKb, pssKb(pidDoApp))
                }
            if (feitos < LANCES_DO_JOGADOR && jogador.partidaAcabou()) {
                app.clicarNoTexto("Nova partida")
                partidas++
            }
        }
        return Jogo(feitos, partidas, respostas, maiorPssKb)
    }

    private fun registrar(
        jogo: Jogo,
        segundos: Double,
        cpuDoApp: Double,
        motores: List<Triple<String, Double, Long>>,
        bateria: String,
    ) {
        Log.i(
            ETIQUETA,
            "partida: ${jogo.lances} lances do jogador em ${jogo.partidas} partida(s), ${"%.0f".format(segundos)} s; " +
                "resposta do Arquimago na tela: média ${jogo.respostasMs.average().toLong()} ms, " +
                "máximo ${jogo.respostasMs.max()} ms",
        )
        Log.i(
            ETIQUETA,
            "app: CPU ${"%.1f".format(cpuDoApp)} s, maior PSS ${"%.0f".format(jogo.maiorPssKb / KB_POR_MB)} MB",
        )
        motores.forEach { (pid, cpu, pico) ->
            Log.i(
                ETIQUETA,
                "motor $pid: CPU ${"%.1f".format(cpu)} s, pico de RSS ${"%.0f".format(pico / KB_POR_MB)} MB",
            )
        }
        val cpuTotal = cpuDoApp + motores.sumOf { it.second }
        Log.i(
            ETIQUETA,
            "total: CPU ${"%.1f".format(cpuTotal)} s em ${"%.0f".format(segundos)} s " +
                "(${"%.0f".format(PORCENTAGEM * cpuTotal / segundos)}% de um núcleo); bateria estimada: $bateria",
        )
    }

    private fun shell(comando: String): String = dispositivo.executeShellCommand(comando)

    /** `utime + stime` do processo, em ticks: campos 14 e 15 de `/proc/<pid>/stat`. */
    private fun ticks(pid: String): Long {
        // O nome do processo vem entre parênteses e pode ter espaço: os campos contam depois do ")"
        val campos = shell("cat /proc/$pid/stat").substringAfterLast(')').trim().split(' ')
        return campos[UTIME].toLong() + campos[STIME].toLong()
    }

    private fun picoKb(pid: String): Long =
        shell("cat /proc/$pid/status")
            .lines()
            .first { it.startsWith("VmHWM:") }
            .filter(Char::isDigit)
            .toLong()

    private fun pssKb(pid: String): Long =
        shell("dumpsys meminfo $pid")
            .lines()
            .firstOrNull { "TOTAL PSS:" in it }
            ?.substringAfter("TOTAL PSS:")
            ?.trim()
            ?.takeWhile(Char::isDigit)
            ?.toLongOrNull() ?: 0L

    /** Os processos do Stockfish são filhos do app (`libstockfish.so`). */
    private fun processosDoMotor(pidDoApp: String): List<String> =
        shell("ps -A -o PID,PPID,NAME")
            .lines()
            .map { it.trim().split(Regex("\\s+")) }
            .filter { it.size == COLUNAS_DO_PS && it[1] == pidDoApp && it[2] == "libstockfish.so" }
            .map { it[0] }

    /** A linha `UID u0aNN: <mAh>` do `batterystats` para o usuário do app. */
    private fun consumoEstimadoMah(pidDoApp: String): String {
        val usuario =
            shell("ps -o USER -p $pidDoApp")
                .lines()
                .last { it.isNotBlank() }
                .trim()
                .replace("_", "")
        return shell("dumpsys batterystats --charged $PACOTE")
            .lines()
            .firstOrNull { it.trim().startsWith("UID $usuario:") }
            ?.substringAfter(':')
            ?.trim()
            ?.let { "$it mAh" } ?: "sem dado"
    }

    private companion object {
        const val SEMENTE = 35L

        // Índices de utime e stime depois do ")" em /proc/<pid>/stat (campos 14 e 15, contando de 1)
        const val UTIME = 11
        const val STIME = 12
    }
}

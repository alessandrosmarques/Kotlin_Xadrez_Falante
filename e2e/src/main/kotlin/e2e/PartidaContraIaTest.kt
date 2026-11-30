package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

private const val ETIQUETA = "PartidaContraIa"

/** Os níveis, como o menu os mostra (doc 07 §4). */
private val NIVEIS = listOf("Aprendiz", "Iniciado", "Adepto", "Feiticeiro", "Mago", "Grão-Mago", "Arquimago")

/** Limite de segurança por partida; a regra dos 75 lances acaba com qualquer partida antes. */
private const val LIMITE_DA_PARTIDA_MS = 15 * 60_000L

/**
 * Passo 33, "uma partida completa contra cada nível roda sem ANR": o teste joga as brancas tocando
 * no tabuleiro como um jogador, com lances legais sorteados (semente fixa por nível), e o
 * computador responde até a partida acabar. Confere que o computador sempre joga a tempo, que o
 * diálogo de ANR nunca aparece e que o sistema não registra ANR do app.
 *
 * Demora (até ~15 min para os 7 níveis no `Pixel_7`). Para rodar só alguns níveis:
 * `-Pandroid.testInstrumentationRunnerArguments.niveis=1-2-3`.
 * Com o emulador ligado: `.\gradlew.bat :e2e:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class PartidaContraIaTest {
    private val dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val app = AppNaTela(dispositivo, contexto)

    /** Cada rodada começa sem partida gravada e com o logcat limpo, para achar só ANRs dela. */
    @Before
    fun comecarDoZero() {
        dispositivo.executeShellCommand("pm clear $PACOTE")
        dispositivo.executeShellCommand("logcat -c")
    }

    /** Critério do passo 33: uma partida completa contra cada nível, sem ANR. */
    @Test
    fun deveJogarUmaPartidaCompletaContraCadaNivelSemAnr() {
        for ((indice, numero) in niveisPedidos().withIndex()) {
            app.abrir(limparTarefa = true)
            // A configuração fica gravada: basta desligar os balões uma vez
            if (indice == 0) app.desligarBaloes()
            jogarPartidaContra(numero)
        }

        val anr = dispositivo.executeShellCommand("logcat -d -s ActivityManager:E")
        assertFalse("o sistema registrou ANR do app:\n$anr", anr.contains("ANR in $PACOTE"))
    }

    private fun niveisPedidos(): List<Int> =
        InstrumentationRegistry
            .getArguments()
            .getString("niveis")
            ?.split('-')
            ?.map { it.trim().toInt() }
            ?: (1..NIVEIS.size).toList()

    private fun jogarPartidaContra(numero: Int) {
        val nome = NIVEIS[numero - 1]
        app.clicarNoTexto("Contra a IA")
        app.clicarNoTexto(nome)
        app.clicarNoTexto("Nova partida")
        val jogador = JogadorNaTela(dispositivo, app, Random(numero))
        val inicio = SystemClock.elapsedRealtime()
        val lances = jogador.jogar()
        assertTrue(
            "partida contra $nome passou do limite",
            SystemClock.elapsedRealtime() - inicio < LIMITE_DA_PARTIDA_MS,
        )
        // O cartão de resultado cobre a tela (o UiAutomator só vê a janela ativa): fecha para ler a faixa
        jogador.fecharCartaoDeResultado()
        val resultado = app.objeto(TAG_RESULTADO).text
        Log.i(
            ETIQUETA,
            "$nome: $resultado, $lances lances do jogador, " +
                "${(SystemClock.elapsedRealtime() - inicio) / MS_POR_SEGUNDO} s",
        )
    }
}

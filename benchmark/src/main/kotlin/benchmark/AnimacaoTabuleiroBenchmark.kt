package io.github.alessandrosmarques.xadrezbruxo.benchmark

import android.graphics.Rect
import android.os.SystemClock
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PACOTE = "io.github.alessandrosmarques.xadrezbruxo"
private const val TAG_TABULEIRO = "tabuleiro"
private const val ESPERA_MS = 5_000L

/** Tempo para a animação do lance terminar (220 ms) antes do próximo toque. */
private const val PAUSA_ENTRE_TOQUES_MS = 350L
private const val REPETICOES = 5

// Geometria do tabuleiro (core/ui/.../GeometriaTabuleiro.kt), em casas
private const val MARGEM_LATERAL = 68f / 118f
private const val ESPACO_ACIMA = 0.6f
private const val CASAS = 8
private const val LARGURA_EM_CASAS = CASAS + 2 * MARGEM_LATERAL
private const val MEIA_CASA = 0.5f

/**
 * Lances que passam por todas as animações: seleção (pulinho), deslize, captura com a peça caindo
 * (5.exd5 e 5...Cxd5) e roque com a torre andando junto (6.O-O).
 */
private val LANCES =
    listOf(
        "e2e4",
        "e7e5",
        "g1f3",
        "b8c6",
        "f1c4",
        "g8f6",
        "f3g5",
        "d7d5",
        "e4d5",
        "f6d5",
        "e1g1",
    )

/**
 * Quadros das animações do tabuleiro (passo 22): joga uma abertura tocando nas casas, como um
 * jogador, e mede a duração de cada quadro. Rode com o emulador ou aparelho ligado:
 * `.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest`. Resultado no doc 09.
 */
@RunWith(AndroidJUnit4::class)
class AnimacaoTabuleiroBenchmark {
    @get:Rule
    val regra = MacrobenchmarkRule()

    /** Joga a abertura em [REPETICOES] partidas novas e mede a duração de cada quadro. */
    @Test
    fun jogarAberturaComAnimacoes() =
        regra.measureRepeated(
            packageName = PACOTE,
            metrics = listOf(FrameTimingMetric()),
            iterations = REPETICOES,
            // Sem modo de abertura: com COLD o app é fechado depois do setupBlock, e aqui interessa
            // medir as animações na partida já aberta, não a abertura do app
            startupMode = null,
            setupBlock = { abrirPartida() },
        ) {
            val encontrado = device.wait(Until.findObject(By.res(TAG_TABULEIRO)), ESPERA_MS)
            val tabuleiro = requireNotNull(encontrado) { "tabuleiro não encontrado" }
            val area = tabuleiro.visibleBounds
            for (lance in LANCES) {
                tocar(area, lance.take(2))
                tocar(area, lance.drop(2))
            }
        }

    private fun MacrobenchmarkScope.abrirPartida() {
        // Cada repetição começa do menu, com a posição inicial: fecha o app da repetição anterior
        killProcess()
        startActivityAndWait()
        device.wait(Until.hasObject(By.text("Nova partida")), ESPERA_MS)
        device.findObject(By.text("Nova partida")).click()
        device.wait(Until.hasObject(By.res(TAG_TABULEIRO)), ESPERA_MS)
    }

    /** Toca no centro da [casa] ("e2") e espera a animação acabar. */
    private fun MacrobenchmarkScope.tocar(
        area: Rect,
        casa: String,
    ) {
        val lado = area.width() / LARGURA_EM_CASAS
        val coluna = "abcdefgh".indexOf(casa[0])
        val linhaDeCima = CASAS - casa[1].digitToInt()
        val x = area.left + (MARGEM_LATERAL + coluna + MEIA_CASA) * lado
        val y = area.top + (ESPACO_ACIMA + linhaDeCima + MEIA_CASA) * lado
        device.click(x.toInt(), y.toInt())
        SystemClock.sleep(PAUSA_ENTRE_TOQUES_MS)
    }
}

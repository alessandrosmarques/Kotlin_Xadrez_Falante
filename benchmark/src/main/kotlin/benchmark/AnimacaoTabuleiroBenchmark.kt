package io.github.alessandrosmarques.xadrezbruxo.benchmark

import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val REPETICOES = 5

/**
 * Quadros das animações do tabuleiro (passo 22): joga uma abertura tocando nas casas, como um
 * jogador, e mede a duração de cada quadro. Comando e resultado no doc 09.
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
            setupBlock = {
                // Cada repetição começa do menu, com a posição inicial: fecha o app da anterior
                killProcess()
                startActivityAndWait()
                desligarRecusasEBaloes()
                abrirPartidaPeloMenu()
            },
        ) {
            jogar(ABERTURA_COM_ANIMACOES)
        }
}

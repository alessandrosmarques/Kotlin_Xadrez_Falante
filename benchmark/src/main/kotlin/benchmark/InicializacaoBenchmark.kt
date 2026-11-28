package io.github.alessandrosmarques.xadrezbruxo.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val REPETICOES = 10

/**
 * Abertura a frio até o menu (passo 58, RNF-06: ≤ 1,5 s). Mede sem compilação prévia, como na
 * primeira abertura sem perfil, e com o Baseline Profile, como o app sai da Play. A diferença
 * entre as duas é o ganho do perfil. Comando e resultado no doc 09.
 */
@RunWith(AndroidJUnit4::class)
class InicializacaoBenchmark {
    @get:Rule
    val regra = MacrobenchmarkRule()

    /** Sem perfil: o código roda interpretado e vai sendo compilado durante o uso. */
    @Test
    fun aFrioSemPerfil() = medir(CompilationMode.None())

    /** Com o Baseline Profile instalado pelo profileinstaller. */
    @Test
    fun aFrioComBaselineProfile() = medir(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun medir(compilacao: CompilationMode) =
        regra.measureRepeated(
            packageName = PACOTE,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = compilacao,
            iterations = REPETICOES,
            startupMode = StartupMode.COLD,
            setupBlock = { pressHome() },
        ) {
            startActivityAndWait()
            // A meta é "até o menu": o botão de nova partida desenhado
            device.wait(Until.hasObject(By.text("Nova partida")), ESPERA_MS)
        }
}

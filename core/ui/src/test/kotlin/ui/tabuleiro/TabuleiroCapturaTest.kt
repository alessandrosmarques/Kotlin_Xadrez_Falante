package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas do tabuleiro (passo 20): o wireframe em 1080×1350 e telas de 5" e 7". Referências em
 * `src/test/screenshots/`; regravar com `.\gradlew.bat :core:ui:recordRoborazziDebug` depois de
 * aprovar a mudança.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabuleiroCapturaTest {
    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    /** Título e subtítulo do wireframe em cima e o tabuleiro embaixo, sobre o papel. */
    @Composable
    private fun TelaDoWireframe(girado: Boolean = false) {
        XadrezBruxoTheme {
            Column(Modifier.fillMaxSize().background(CoresXadrezBruxo.Papel)) {
                // Textos só da captura (o título do app vem de strings.xml na tela de menu)
                Column(Modifier.padding(start = 30.dp, top = 24.dp).height(106.dp)) {
                    Text("XadrezBruxo", style = MaterialTheme.typography.headlineLarge, color = CoresXadrezBruxo.Tinta)
                    Text(
                        "as peças têm opinião",
                        style = MaterialTheme.typography.bodyLarge,
                        color = CoresXadrezBruxo.AzulCaneta,
                    )
                }
                Tabuleiro(posicaoInicialDoWireframe(), girado = girado)
            }
        }
    }

    @Test
    @Config(qualifiers = "w540dp-h675dp-xhdpi")
    fun `deve bater com o wireframe em 1080 x 1350`() {
        captureRoboImage("src/test/screenshots/tabuleiro-wireframe-1080x1350.png", opcoes) { TelaDoWireframe() }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `deve caber num celular de 5 polegadas`() {
        captureRoboImage("src/test/screenshots/tabuleiro-celular-5pol.png", opcoes) { TelaDoWireframe() }
    }

    @Test
    @Config(qualifiers = "w600dp-h960dp-hdpi")
    fun `deve caber num tablet de 7 polegadas`() {
        captureRoboImage("src/test/screenshots/tabuleiro-tablet-7pol.png", opcoes) { TelaDoWireframe() }
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `deve girar com as pretas embaixo e as pecas em pe`() {
        captureRoboImage("src/test/screenshots/tabuleiro-girado.png", opcoes) { TelaDoWireframe(girado = true) }
    }
}

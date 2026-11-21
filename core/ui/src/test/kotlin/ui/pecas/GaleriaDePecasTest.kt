package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas de tela das peças (passo 19). As referências aprovadas ficam em `src/test/screenshots/`
 * e o CI compara cada build com elas (`verifyRoborazziDebug`).
 *
 * Gravar de novo depois de uma mudança aprovada na arte:
 * `.\gradlew.bat :core:ui:recordRoborazziDebug`, conferir as imagens e versionar.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w720dp-h400dp-xhdpi")
class GaleriaDePecasTest {
    // A referência é gravada no Windows e o CI roda no Linux: a suavização das bordas muda alguns
    // pixels. 1 % de diferença tolera isso e ainda pega qualquer mudança de forma, cor ou rosto
    private val opcoes =
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve desenhar as doze pecas como no wireframe`() {
        captureRoboImage("src/test/screenshots/galeria-de-pecas.png", opcoes) {
            XadrezBruxoTheme { GaleriaDePecas() }
        }
    }

    @Test
    fun `deve desenhar as doze pecas na skin bruxaria`() {
        captureRoboImage("src/test/screenshots/galeria-bruxaria.png", opcoes) {
            XadrezBruxoTheme { GaleriaDePecas(skin = SkinPeca.BRUXARIA) }
        }
    }

    @Test
    fun `deve desenhar as expressoes extremas`() {
        captureRoboImage("src/test/screenshots/expressoes-extremas.png", opcoes) {
            XadrezBruxoTheme { ExpressoesExtremas() }
        }
    }
}

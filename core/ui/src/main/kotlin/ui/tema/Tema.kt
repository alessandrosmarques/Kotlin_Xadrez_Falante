package io.github.alessandrosmarques.xadrezbruxo.ui.tema

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Tema do XadrezBruxo: papel, nanquim e fontes manuscritas (docs/13-identidade-visual.md).
 * Toda tela do app é desenhada dentro dele.
 */
@Composable
fun XadrezBruxoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaDeCores,
        typography = TipografiaXadrezBruxo,
        shapes = FormasXadrezBruxo,
        content = content,
    )
}

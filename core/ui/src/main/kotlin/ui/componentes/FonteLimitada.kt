package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** Até onde a fonte do sistema aumenta o texto de uma área limitada (130 %). */
const val FONTE_MAXIMA_NA_PARTIDA = 1.3f

/**
 * O [conteudo] com a escala da fonte do sistema limitada a [maxima] (passo 57). Só para as áreas
 * da tela da partida, que não rola (rolar brigaria com o arrasto das peças): a fonte ainda cresce,
 * mas sem empurrar os botões para fora da tela. As outras telas rolam e seguem a fonte inteira.
 */
@Composable
fun FonteLimitada(
    maxima: Float = FONTE_MAXIMA_NA_PARTIDA,
    conteudo: @Composable () -> Unit,
) {
    val densidade = LocalDensity.current
    val limitada = Density(densidade.density, minOf(densidade.fontScale, maxima))
    CompositionLocalProvider(LocalDensity provides limitada, content = conteudo)
}

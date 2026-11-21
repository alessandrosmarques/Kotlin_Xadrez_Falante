package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Altura das barras de confiança, moral e XP. */
private val AlturaDaBarra = 12.dp

/**
 * Barra de progresso no traço do wireframe (passo 43): trilho claro com contorno de nanquim e o
 * preenchimento na [cor]. [fracao] vai de 0 a 1. Usada na partida e na tela do exército.
 */
@Composable
fun BarraXadrezBruxo(
    fracao: Float,
    cor: Color,
    modifier: Modifier = Modifier,
) {
    val forma = MaterialTheme.shapes.small
    Box(
        modifier
            .height(AlturaDaBarra)
            .background(CoresXadrezBruxo.Neutro, forma)
            .border(Medidas.contorno / 2, MaterialTheme.colorScheme.outline, forma),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fracao.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(cor, forma),
        )
    }
}

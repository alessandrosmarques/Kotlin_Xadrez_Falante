package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Tamanho do desenho das três linhas, dentro do alvo de toque de 48 dp. */
private val TamanhoDoDesenho = 28.dp

/** Leve inclinação de cada linha, como traço feito à mão no wireframe (em frações da largura). */
private val InclinacaoDasLinhas = listOf(0.04f, -0.03f, 0.02f)

/**
 * Botão de menu (as três linhas no canto do wireframe), desenhado em nanquim em vez de usar um
 * ícone do Material, para seguir o traço do jogo.
 */
@Composable
fun IconeMenu(
    descricao: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tinta = MaterialTheme.colorScheme.outline
    Box(
        modifier =
            modifier
                .size(Medidas.alvoToque)
                .clickable(role = Role.Button, onClick = aoTocar)
                .semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(TamanhoDoDesenho)) {
            val espessura = Medidas.contorno.toPx()
            InclinacaoDasLinhas.forEachIndexed { i, inclinacao ->
                // Três linhas: no topo, no meio e embaixo do desenho
                val y = espessura / 2 + i * (size.height - espessura) / (InclinacaoDasLinhas.size - 1)
                drawLine(
                    color = tinta,
                    start = Offset(espessura / 2, y - inclinacao * size.width),
                    end = Offset(size.width - espessura / 2, y + inclinacao * size.width),
                    strokeWidth = espessura,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

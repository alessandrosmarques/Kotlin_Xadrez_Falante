package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/**
 * Botão no estilo dos cartões do wireframe: fundo claro, contorno de nanquim e cantos redondos.
 *
 * @param destaque `true` para a ação principal da tela (fundo amarelo, como o botão Dica).
 * @param compacto menos espaço lateral e texto que encolhe para caber, para a fileira de ações
 *   (Dica, Desfazer, Empate, Desistir).
 */
@Composable
fun BotaoXadrezBruxo(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destaque: Boolean = false,
    compacto: Boolean = false,
) {
    val cores = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = Medidas.alvoToque),
        contentPadding =
            if (compacto) {
                PaddingValues(horizontal = Medidas.espacoItem / 2, vertical = Medidas.espacoItem / 2)
            } else {
                ButtonDefaults.ContentPadding
            },
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(Medidas.contorno, cores.outline),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = if (destaque) cores.secondaryContainer else cores.surface,
                contentColor = cores.onSurface,
            ),
    ) {
        val estilo = MaterialTheme.typography.labelLarge
        if (compacto) {
            // Na fileira de ações o texto encolhe para caber, em vez de ser cortado ("Desfaz…")
            BasicText(
                text = texto,
                style = estilo.copy(color = LocalContentColor.current),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = TEXTO_MINIMO, maxFontSize = estilo.fontSize),
            )
        } else {
            // Com a fonte grande (passo 57), o texto quebra a linha em vez de ser cortado
            Text(text = texto, style = estilo, textAlign = TextAlign.Center)
        }
    }
}

/** Menor tamanho do texto de um botão compacto que ainda se lê bem. */
private val TEXTO_MINIMO = 12.sp

@Preview
@Composable
private fun PreviaBotoes() {
    XadrezBruxoTheme {
        BotaoXadrezBruxo(texto = "Nova partida", onClick = {}, destaque = true)
    }
}

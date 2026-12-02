package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Identificador da faixa de lances (testes e o teste de ponta a ponta do passo 27). */
const val TAG_LANCES = "lances"

/** Altura mínima da faixa, mesmo antes do primeiro lance. */
private val AlturaDaFaixa = 40.dp

/**
 * Faixa com os lances da partida, como a do wireframe: `1. e4 e5 2. Cf3 Cc6`, com o último lance
 * em azul caneta. Rola sozinha para o fim a cada lance novo.
 */
@Composable
fun FaixaDeLances(
    lancesSan: List<String>,
    modifier: Modifier = Modifier,
) {
    val rolagem = rememberScrollState()
    LaunchedEffect(lancesSan.size) { rolagem.animateScrollTo(rolagem.maxValue) }
    // Vazia, a faixa (que rola) ficava sem nada para o leitor de tela ler (Accessibility Scanner,
    // passo 57)
    val semLances = stringResource(R.string.partida_sem_lances)
    Text(
        text = textoDosLances(lancesSan),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = AlturaDaFaixa)
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small)
                .border(Medidas.contorno, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                .padding(horizontal = Medidas.espacoItem, vertical = Medidas.espacoItem / 2)
                .horizontalScroll(rolagem)
                .semantics { if (lancesSan.isEmpty()) contentDescription = semLances }
                .testTag(TAG_LANCES),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun textoDosLances(lancesSan: List<String>) =
    buildAnnotatedString {
        lancesSan.forEachIndexed { i, san ->
            // Antes do lance das brancas vai o número do lance completo
            if (i % 2 == 0) append("${i / 2 + 1}. ")
            if (i == lancesSan.lastIndex) {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(san) }
            } else {
                append(san)
            }
            if (i < lancesSan.lastIndex) append(' ')
        }
    }

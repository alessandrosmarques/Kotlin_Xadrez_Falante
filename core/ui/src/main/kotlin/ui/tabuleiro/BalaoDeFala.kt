package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Identificador do balão de fala, para os testes de tela. */
const val TAG_BALAO_DE_FALA = "balao-de-fala"

/** Linhas do balão: as falas cabem em duas (passo 47); as outras são folga para nome longo e fonte grande. */
private const val LINHAS_DO_BALAO = 4

/** Quanto o balão sobe além da casa, em casas: a cabeça da peça passa da borda de cima dela. */
internal const val CABECA_DA_PECA = 0.55f

/** Largura máxima do balão, em casas: cabe sobre o tabuleiro sem esconder metade dele. */
internal const val LARGURA_DO_BALAO_EM_CASAS = 5.2f

/** A peça da [casa] diz o [texto] (passo 49). */
data class FalaNoTabuleiro(
    val casa: CasaTabuleiro,
    val texto: String,
)

/**
 * O balão de fala no traço do wireframe (doc 13): papel claro, contorno de nanquim e cantos
 * redondos. Tocar fecha. O leitor de tela anuncia a fala quando ela aparece.
 */
@Composable
fun BalaoDeFala(
    texto: String,
    aoFechar: () -> Unit,
    modifier: Modifier = Modifier,
    larguraMaxima: Dp = 220.dp,
) {
    Text(
        text = texto,
        modifier =
            modifier
                .widthIn(max = larguraMaxima)
                .testTag(TAG_BALAO_DE_FALA)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .clickable(onClick = aoFechar)
                .background(CoresXadrezBruxo.Claro, FORMA)
                .border(Medidas.contorno, CoresXadrezBruxo.Tinta, FORMA)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = CoresXadrezBruxo.Tinta,
        textAlign = TextAlign.Center,
        maxLines = LINHAS_DO_BALAO,
    )
}

private val FORMA = RoundedCornerShape(14.dp)

@Preview
@Composable
private fun PreviaBalaoDeFala() {
    XadrezBruxoTheme {
        BalaoDeFala("Bah, me bota em é quatro, tchê!", aoFechar = {})
    }
}

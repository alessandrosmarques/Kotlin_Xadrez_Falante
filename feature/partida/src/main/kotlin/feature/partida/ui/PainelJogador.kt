package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

private const val MS_POR_SEGUNDO = 1_000L
private const val SEGUNDOS_POR_MINUTO = 60L

/** Espaço interno dos painéis e do relógio. */
private val RespiroDoPainel = 12.dp

/**
 * Painel de um jogador, como os cartões do wireframe `wireframe-partida.jpg`: nome do lado,
 * "sua vez" (ou "xeque!") em azul caneta e o relógio à direita, em amarelo enquanto corre.
 *
 * @param tempoMs tempo restante, ou `null` numa partida sem relógio.
 * @param correndo se o relógio deste lado está correndo.
 * @param nivelIa nome do nível, se este lado é o computador (passo 33): "Pretas · Mago".
 * @param pensando o computador está pensando: o painel mostra "pensando…".
 */
@Composable
fun PainelJogador(
    cor: Cor,
    daVez: Boolean,
    emXeque: Boolean,
    tempoMs: Long?,
    correndo: Boolean,
    modifier: Modifier = Modifier,
    nivelIa: String? = null,
    pensando: Boolean = false,
) {
    val cores = MaterialTheme.colorScheme
    val lado = stringResource(if (cor == Cor.BRANCA) R.string.partida_brancas else R.string.partida_pretas)
    val nome = if (nivelIa == null) lado else stringResource(R.string.partida_nome_da_ia, lado, nivelIa)
    val situacao = situacaoDoPainel(daVez, emXeque, pensando)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(cores.surface, MaterialTheme.shapes.medium)
                .border(Medidas.contorno, cores.outline, MaterialTheme.shapes.medium)
                .padding(horizontal = Medidas.margemTela, vertical = RespiroDoPainel)
                .semantics(mergeDescendants = true) {
                    if (situacao != null) stateDescription = situacao
                },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(text = nome, style = MaterialTheme.typography.titleLarge, color = cores.onSurface)
            Text(
                text = situacao.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (emXeque) cores.error else cores.primary,
            )
        }
        if (tempoMs != null) Relogio(tempoMs, correndo, nome)
    }
}

/** "pensando…" (computador), "xeque!" ou "sua vez", ou nada fora da vez. */
@Composable
private fun situacaoDoPainel(
    daVez: Boolean,
    emXeque: Boolean,
    pensando: Boolean,
): String? =
    when {
        !daVez -> null
        pensando -> stringResource(R.string.partida_pensando)
        emXeque -> stringResource(R.string.partida_xeque)
        else -> stringResource(R.string.partida_sua_vez)
    }

@Composable
private fun Relogio(
    tempoMs: Long,
    correndo: Boolean,
    nome: String,
) {
    val cores = MaterialTheme.colorScheme
    val texto = formatarTempo(tempoMs)
    val descricao = stringResource(R.string.partida_relogio_de, nome, texto)
    Text(
        text = texto,
        modifier =
            Modifier
                .background(
                    if (correndo) cores.secondaryContainer else cores.surfaceVariant,
                    MaterialTheme.shapes.small,
                ).border(Medidas.contorno, cores.outline, MaterialTheme.shapes.small)
                .padding(horizontal = RespiroDoPainel, vertical = RespiroDoPainel / 2)
                .semantics { contentDescription = descricao },
        // Números em Shantell Sans, como nos painéis do wireframe (doc 13)
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (correndo) FontWeight.Bold else FontWeight.Normal,
        color = cores.onSurface,
    )
}

/**
 * Tempo como `m:ss`, arredondado para cima: mostra `0:00` só quando o tempo acabou de fato.
 * Dígitos e dois-pontos não dependem de idioma, por isso não vão para o `strings.xml`.
 */
internal fun formatarTempo(ms: Long): String {
    val segundos = (ms.coerceAtLeast(0L) + MS_POR_SEGUNDO - 1) / MS_POR_SEGUNDO
    val minutos = segundos / SEGUNDOS_POR_MINUTO
    return "$minutos:${(segundos % SEGUNDOS_POR_MINUTO).toString().padStart(2, '0')}"
}

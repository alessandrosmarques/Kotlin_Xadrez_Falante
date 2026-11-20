package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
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
    moral: Int? = null,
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
                .padding(horizontal = Medidas.margemTela, vertical = RespiroDoPainel * 2 / 3)
                .semantics(mergeDescendants = true) {
                    if (situacao != null) stateDescription = situacao
                },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // O computador tem rosto, como no wireframe: o rei dele
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (nivelIa != null) AvatarDaIa(cor)
            Column {
                Text(text = nome, style = MaterialTheme.typography.titleLarge, color = cores.onSurface)
                Text(
                    text = situacao.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (emXeque) cores.error else cores.primary,
                )
            }
        }
        if (moral != null) Moral(moral, Modifier.weight(1f).padding(horizontal = RespiroDoPainel))
        if (tempoMs != null) Relogio(tempoMs, correndo, nome)
    }
}

/** Tamanho do avatar do computador. */
private val Avatar = 48.dp

@Composable
private fun AvatarDaIa(cor: Cor) {
    val lado = if (cor == Cor.BRANCA) LadoPeca.BRANCO else LadoPeca.PRETO
    Box(
        modifier =
            Modifier
                .padding(end = RespiroDoPainel)
                .size(Avatar)
                .clip(CircleShape)
                .background(CoresXadrezBruxo.Neutro, CircleShape)
                .border(Medidas.contorno, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Só o rosto: a peça maior que o círculo, cortada embaixo
        PecaXadrezBruxo(FiguraPeca.REI, lado, Modifier.requiredHeight(Avatar * 2).offset(y = Avatar / 8))
    }
}

/** A moral do exército (passo 43, RF-22): rótulo, barra em azul caneta e a porcentagem. */
@Composable
private fun Moral(
    moral: Int,
    modifier: Modifier = Modifier,
) {
    val texto = stringResource(R.string.partida_moral_valor, moral)
    Column(modifier) {
        Text(stringResource(R.string.partida_moral), style = MaterialTheme.typography.bodyMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement =
                Arrangement.spacedBy(RespiroDoPainel / 2),
        ) {
            Barra(moral / CEM_POR_CENTO, CoresXadrezBruxo.AzulCaneta, Modifier.weight(1f))
            Text(texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** A moral vai de 0 a 100. */
private const val CEM_POR_CENTO = 100f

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

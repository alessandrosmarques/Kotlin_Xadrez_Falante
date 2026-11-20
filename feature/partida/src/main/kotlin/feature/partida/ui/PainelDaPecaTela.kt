package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PainelDaPeca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Identificador do painel da peça, para os testes de tela. */
const val TAG_PAINEL_DA_PECA = "painel-da-peca"

/** Tamanho do retrato redondo, como no wireframe. */
private val Retrato = 72.dp

/** Altura das barras de confiança, moral e XP. */
private val AlturaDaBarra = 12.dp

/** Largura da coluna dos rótulos (Confiança, Sabedoria, XP), para as barras ficarem alinhadas. */
private val LarguraDoRotulo = 84.dp

/**
 * Estrelas da sabedoria. São símbolos, não texto de idioma; o nível por extenso vai no
 * `strings.xml` e na descrição para leitores de tela.
 */
private const val ESTRELA_CHEIA = "★"
private const val ESTRELA_VAZIA = "☆"

/**
 * O painel da peça tocada (passo 43, wireframe da partida): retrato com o rosto do humor, nome,
 * identidade e sotaque, a confiança em barra (vermelha quando baixa) com o rótulo do humor, a
 * sabedoria em estrelas e o XP até o próximo nível. Para o leitor de tela, uma frase só.
 */
@Composable
fun PainelDaPecaTela(
    painel: PainelDaPeca,
    modifier: Modifier = Modifier,
) {
    val cores = MaterialTheme.colorScheme
    val humor = rotuloDoHumor(painel.humor)
    val descricao =
        stringResource(R.string.painel_descricao, painel.nome, painel.confianca, humor, painel.nivel, painel.xp)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(cores.surface, MaterialTheme.shapes.medium)
                .border(Medidas.contorno, cores.outline, MaterialTheme.shapes.medium)
                .padding(horizontal = Medidas.espacoItem, vertical = Medidas.espacoItem / 2)
                .testTag(TAG_PAINEL_DA_PECA)
                .clearAndSetSemantics { contentDescription = descricao },
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RetratoDaPeca(painel)
        DadosDaPeca(painel, humor)
    }
}

/** Nome, identidade e as três linhas: confiança, sabedoria e XP. */
@Composable
private fun DadosDaPeca(
    painel: PainelDaPeca,
    humor: String,
) {
    val cores = MaterialTheme.colorScheme
    Column {
        Text(painel.nome, style = MaterialTheme.typography.titleMedium, color = cores.onSurface)
        Text(
            stringResource(R.string.painel_identidade, painel.codigo, painel.sotaque.lowercase()),
            style = MaterialTheme.typography.bodyMedium,
            color = cores.primary,
        )
        val corDaConfianca = corDaFaixa(painel.faixa)
        Linha(stringResource(R.string.painel_confianca)) {
            Barra(painel.confianca / CEM, corDaConfianca, Modifier.weight(1f))
            Text(
                stringResource(R.string.painel_confianca_valor, painel.confianca, humor),
                style = MaterialTheme.typography.bodyMedium,
                color = corDaConfianca,
            )
        }
        Linha(stringResource(R.string.painel_sabedoria)) {
            Text(
                ESTRELA_CHEIA.repeat(painel.nivel) + ESTRELA_VAZIA.repeat(painel.niveis - painel.nivel),
                style = MaterialTheme.typography.bodyLarge,
                color = CoresXadrezBruxo.Ouro,
                maxLines = 1,
            )
            Text(
                stringResource(R.string.painel_nivel, painel.nivel),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
        }
        Linha(stringResource(R.string.painel_xp)) { BarraDeXp(painel) }
    }
}

/** O retrato: a peça com o rosto do humor, dentro de um círculo. */
@Composable
private fun RetratoDaPeca(painel: PainelDaPeca) {
    val lado = if (painel.cor == Cor.BRANCA) LadoPeca.BRANCO else LadoPeca.PRETO
    Box(
        modifier =
            Modifier
                .size(Retrato)
                .clip(CircleShape)
                .background(CoresXadrezBruxo.Neutro, CircleShape)
                .border(Medidas.contorno, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Como no wireframe: a peça grande, com o rosto no centro, cortada pelo círculo
        PecaXadrezBruxo(
            figura = figura(painel.tipo),
            lado = lado,
            modifier = Modifier.requiredHeight(Retrato * 2).offset(y = Retrato / 8),
            // O retrato olha para quem segura o aparelho
            expressao = painel.rosto.paraDesenho(embaixo = true),
        )
    }
}

@Composable
private fun Linha(
    rotulo: String,
    conteudo: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(Medidas.espacoItem / 2),
    ) {
        Text(rotulo, modifier = Modifier.width(LarguraDoRotulo), style = MaterialTheme.typography.bodyMedium)
        conteudo()
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BarraDeXp(painel: PainelDaPeca) {
    val proximo = painel.xpDoProximo
    val fracao =
        if (proximo == null) {
            1f
        } else {
            ((painel.xp - painel.xpDoNivel).toFloat() / (proximo - painel.xpDoNivel)).coerceIn(0f, 1f)
        }
    Barra(fracao, CoresXadrezBruxo.Ouro, Modifier.weight(1f))
    Text(
        if (proximo == null) {
            stringResource(R.string.painel_xp_maximo, painel.xp)
        } else {
            stringResource(R.string.painel_xp_valor, painel.xp, proximo)
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * Barra de progresso no traço do wireframe: trilho claro com contorno de nanquim e o
 * preenchimento na [cor]. [fracao] vai de 0 a 1.
 */
@Composable
internal fun Barra(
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

/** A confiança baixa em vermelho, a alta em verde e a do meio em azul caneta (doc 13). */
internal fun corDaFaixa(faixa: FaixaDeComportamento): Color =
    when (faixa) {
        FaixaDeComportamento.LEAL -> CoresXadrezBruxo.Verde
        FaixaDeComportamento.NEUTRA -> CoresXadrezBruxo.AzulCaneta
        FaixaDeComportamento.DESCONFIADA, FaixaDeComportamento.REBELDE -> CoresXadrezBruxo.Vermelho
    }

/** O rótulo do humor, do `strings.xml`. */
@Composable
internal fun rotuloDoHumor(humor: Humor): String =
    stringResource(
        when (humor) {
            Humor.CONFIANTE -> R.string.humor_confiante
            Humor.NEUTRO -> R.string.humor_neutro
            Humor.DESCONFIADO -> R.string.humor_desconfiado
            Humor.BRAVO -> R.string.humor_bravo
            Humor.COM_MEDO -> R.string.humor_com_medo
        },
    )

/** Confiança e moral vão de 0 a 100. */
private const val CEM = 100f

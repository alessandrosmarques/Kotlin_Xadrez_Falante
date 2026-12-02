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
import androidx.compose.foundation.layout.widthIn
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
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BarraXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.FonteLimitada
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Identificador do painel da peça, para os testes de tela. */
const val TAG_PAINEL_DA_PECA = "painel-da-peca"

/** Tamanho do retrato redondo, como no wireframe. */
private val Retrato = 72.dp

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
    // Para o leitor de tela, uma frase com os mesmos textos que aparecem no painel: o Accessibility
    // Scanner aponta texto visível que o leitor não lê (passo 57)
    val descricao =
        stringResource(
            R.string.painel_descricao,
            painel.nome,
            stringResource(R.string.painel_identidade, painel.codigo, painel.sotaque.lowercase()),
            stringResource(R.string.painel_confianca_valor, painel.confianca, humor),
            stringResource(R.string.painel_nivel, painel.nivel),
            textoDoXp(painel),
        )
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
        // A tela da partida não rola: o painel segue a fonte do sistema só até 130 % (passo 57)
        FonteLimitada { DadosDaPeca(painel, humor) }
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
                color = CoresXadrezBruxo.OuroTexto,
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
            skin = painel.skin.paraDesenho(),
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
        // Largura mínima para alinhar as linhas; com a fonte grande (passo 57) o rótulo cresce em
        // vez de quebrar no meio da palavra ("Confianç-a")
        Text(
            rotulo,
            modifier = Modifier.widthIn(min = LarguraDoRotulo),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            softWrap = false,
        )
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
    Text(textoDoXp(painel), style = MaterialTheme.typography.bodyMedium)
}

/** A barra do wireframe, do `:core:ui`. */
@Composable
internal fun Barra(
    fracao: Float,
    cor: Color,
    modifier: Modifier = Modifier,
) = BarraXadrezBruxo(fracao, cor, modifier)

/** A confiança baixa em vermelho, a alta em verde e a do meio em azul caneta (doc 13). */
internal fun corDaFaixa(faixa: FaixaDeComportamento): Color =
    when (faixa) {
        FaixaDeComportamento.LEAL -> CoresXadrezBruxo.VerdeTexto
        FaixaDeComportamento.NEUTRA -> CoresXadrezBruxo.AzulCaneta
        FaixaDeComportamento.DESCONFIADA, FaixaDeComportamento.REBELDE -> CoresXadrezBruxo.VermelhoTexto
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

/** O XP como aparece no painel: "5 / 100", ou "900 · nível máximo" no último nível. */
@Composable
private fun textoDoXp(painel: PainelDaPeca): String =
    painel.xpDoProximo?.let { stringResource(R.string.painel_xp_valor, painel.xp, it) }
        ?: stringResource(R.string.painel_xp_maximo, painel.xp)

package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PecaNoResumo
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResumoNaTela
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Identificador do resumo da partida, para os testes de tela. */
const val TAG_RESUMO = "resumo-da-partida"

/** Retrato pequeno de cada peça na lista. */
private val RetratoPequeno = 36.dp

/**
 * Altura máxima da lista de peças: o cartão continua com os botões à vista, e a lista rola.
 * Cabem umas três peças, as que mais mudaram, que vêm primeiro; o corte da quarta mostra que rola.
 */
private val AlturaDaLista = 168.dp

/**
 * O resumo de um exército no fim da partida (passo 44, RF-28): a fala de encerramento, a moral de
 * antes e de depois, quem subiu de nível e, peça por peça, a confiança e o XP. Com números, como
 * decidido para o resumo (Q5).
 *
 * @param comCor põe a cor no título, quando há dois exércitos (modo local).
 */
@Composable
fun ResumoDaPartidaTela(
    resumo: ResumoNaTela,
    comCor: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().testTag(TAG_RESUMO),
        verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TituloDoResumo(resumo, comCor)
        FalaDeEncerramento(resumo)
        Text(
            stringResource(R.string.resumo_moral, resumo.moralAntes, resumo.moralDepois),
            style = MaterialTheme.typography.bodyLarge,
            color = corDaVariacao(resumo.moralDepois - resumo.moralAntes),
        )
        resumo.pecas.filter { it.subiu }.forEach { peca ->
            Text(
                stringResource(R.string.resumo_subiu, peca.nome, peca.nivelDepois),
                style = MaterialTheme.typography.bodyLarge,
                color = CoresXadrezBruxo.OuroTexto,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            Modifier.fillMaxWidth().heightIn(max = AlturaDaLista).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2),
        ) {
            resumo.pecas.forEach { LinhaDaPeca(it, resumo.cor) }
        }
    }
}

@Composable
private fun TituloDoResumo(
    resumo: ResumoNaTela,
    comCor: Boolean,
) {
    Text(
        text =
            if (comCor) {
                stringResource(R.string.resumo_titulo_cor, nomeDaCor(resumo.cor))
            } else {
                stringResource(R.string.resumo_titulo)
            },
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun FalaDeEncerramento(resumo: ResumoNaTela) {
    val fala = resumo.fala ?: return
    // Fala e autor num item só: "— Rei" sozinho se repetia nos dois exércitos (Accessibility Scanner)
    Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "“$fala”",
            style = MaterialTheme.typography.bodyLarge,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.resumo_fala_autor, resumo.quemFala),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Uma peça: retrato, nome, a confiança de antes e de depois e o XP ganho. Uma frase para o leitor de tela. */
@Composable
private fun LinhaDaPeca(
    peca: PecaNoResumo,
    cor: Cor,
) {
    val descricao = descricaoDa(peca)
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = descricao },
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RetratoPequeno(peca, cor)
        Column(Modifier.weight(1f)) {
            Text(peca.nome, style = MaterialTheme.typography.bodyLarge)
            if (!peca.sobreviveu) {
                Text(
                    stringResource(R.string.resumo_capturada),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Text(
            stringResource(R.string.resumo_confianca, peca.confiancaAntes, peca.confiancaDepois),
            style = MaterialTheme.typography.bodyMedium,
            color = corDaVariacao(peca.confiancaDepois - peca.confiancaAntes),
        )
        Text(
            stringResource(R.string.resumo_xp, peca.xpGanho),
            style = MaterialTheme.typography.bodyMedium,
            color = CoresXadrezBruxo.OuroTexto,
        )
    }
}

/**
 * A linha inteira numa frase, para o leitor de tela, com os mesmos textos que aparecem nela e a casa
 * de origem: duas torres com os mesmos números davam descrições iguais, e o Accessibility Scanner
 * aponta texto visível que o leitor não lê (passo 57).
 */
@Composable
private fun descricaoDa(peca: PecaNoResumo): String {
    val subiu = if (peca.subiu) stringResource(R.string.resumo_peca_descricao_subiu, peca.nivelDepois) else ""
    val capturada = if (peca.sobreviveu) "" else stringResource(R.string.resumo_peca_descricao_capturada)
    val quem =
        if (peca.codigo.isBlank()) peca.nome else stringResource(R.string.resumo_peca_com_casa, peca.nome, peca.codigo)
    return stringResource(
        R.string.resumo_peca_descricao,
        quem,
        stringResource(R.string.resumo_confianca, peca.confiancaAntes, peca.confiancaDepois),
        stringResource(R.string.resumo_xp, peca.xpGanho),
        subiu + capturada,
    )
}

@Composable
private fun RetratoPequeno(
    peca: PecaNoResumo,
    cor: Cor,
) {
    Box(
        Modifier
            .size(RetratoPequeno)
            .clip(CircleShape)
            .background(CoresXadrezBruxo.Neutro, CircleShape)
            .border(Medidas.contorno / 2, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Como o retrato do painel da peça (passo 43), em tamanho menor
        PecaXadrezBruxo(
            figura = figura(peca.tipo),
            lado = if (cor == Cor.BRANCA) LadoPeca.BRANCO else LadoPeca.PRETO,
            modifier = Modifier.requiredHeight(RetratoPequeno * 2).offset(y = RetratoPequeno / 8),
            expressao = peca.rosto.paraDesenho(embaixo = true),
            skin = peca.skin.paraDesenho(),
        )
    }
}

/** Subiu em verde, caiu em vermelho, ficou igual na cor do texto (doc 13). */
@Composable
private fun corDaVariacao(variacao: Int): Color =
    when {
        variacao > 0 -> CoresXadrezBruxo.VerdeTexto
        variacao < 0 -> CoresXadrezBruxo.VermelhoTexto
        else -> MaterialTheme.colorScheme.onSurface
    }

@Composable
private fun nomeDaCor(cor: Cor): String =
    stringResource(if (cor == Cor.BRANCA) R.string.resultado_cor_brancas else R.string.resultado_cor_pretas)

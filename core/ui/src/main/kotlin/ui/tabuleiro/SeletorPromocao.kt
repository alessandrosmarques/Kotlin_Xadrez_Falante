package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.ui.R
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Peças a que o peão pode promover, na ordem do balão (FIDE 3.7.5.1). */
private val OPCOES = listOf(FiguraPeca.DAMA, FiguraPeca.TORRE, FiguraPeca.BISPO, FiguraPeca.CAVALO)

/** Largura de cada peça no balão, em casas. */
private const val PECA_NO_BALAO = 0.9f

/**
 * Promoção esperando a escolha do jogador (passo 23): o peão chegou em [casa] e é do [lado].
 */
data class PromocaoPendente(
    val casa: CasaTabuleiro,
    val lado: LadoPeca,
)

/**
 * Balão com as quatro peças da promoção (dama, torre, bispo e cavalo), desenhadas na cor de quem
 * promove. Tocar numa peça chama [aoEscolher]. Cada peça tem descrição para leitores de tela.
 */
@Composable
fun SeletorPromocao(
    lado: LadoPeca,
    aoEscolher: (FiguraPeca) -> Unit,
    modifier: Modifier = Modifier,
    larguraDaPeca: Dp = 40.dp,
) {
    val titulo = stringResource(R.string.promocao_titulo)
    Row(
        modifier
            .semantics { contentDescription = titulo }
            .background(CoresXadrezBruxo.Claro, FORMA_BALAO)
            .border(Medidas.contorno, CoresXadrezBruxo.Tinta, FORMA_BALAO)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for (figura in OPCOES) {
            val nome = stringResource(nomeDa(figura))
            Box(
                Modifier
                    .defaultMinSize(minWidth = Medidas.alvoToque, minHeight = Medidas.alvoToque)
                    .clickable { aoEscolher(figura) }
                    .semantics {
                        contentDescription = nome
                        role = Role.Button
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                PecaXadrezBruxo(figura, lado, Modifier.width(larguraDaPeca))
            }
        }
    }
}

private val FORMA_BALAO = RoundedCornerShape(14.dp)

private fun nomeDa(figura: FiguraPeca): Int =
    when (figura) {
        FiguraPeca.DAMA -> R.string.promocao_dama
        FiguraPeca.TORRE -> R.string.promocao_torre
        FiguraPeca.BISPO -> R.string.promocao_bispo
        FiguraPeca.CAVALO -> R.string.promocao_cavalo
        FiguraPeca.PEAO, FiguraPeca.REI -> error("o peão não promove a $figura (FIDE 3.7.5.1)")
    }

/** Põe o balão da promoção sobre a casa de chegada do peão (ver [BalaoSobreACasa]). */
@Composable
internal fun BoxScope.BalaoDePromocaoSobreACasa(
    geometria: GeometriaTabuleiro,
    promocao: PromocaoPendente,
    aoEscolher: (FiguraPeca) -> Unit,
) {
    val larguraDaPeca = with(LocalDensity.current) { (PECA_NO_BALAO * geometria.casa).toDp() }
    BalaoSobreACasa(geometria, promocao.casa) {
        SeletorPromocao(promocao.lado, aoEscolher, larguraDaPeca = larguraDaPeca)
    }
}

@Preview
@Composable
private fun PreviaSeletorPromocao() {
    XadrezBruxoTheme {
        SeletorPromocao(LadoPeca.BRANCO, aoEscolher = {})
    }
}

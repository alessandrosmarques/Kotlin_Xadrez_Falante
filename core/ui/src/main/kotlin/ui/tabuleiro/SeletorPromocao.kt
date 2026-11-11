package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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

/**
 * Põe o balão da promoção sobre a casa do tabuleiro: abaixo dela quando a casa está na metade de
 * cima da tela (a 8ª fileira, com as brancas embaixo), acima quando está na de baixo, e sempre
 * dentro da largura do tabuleiro. Um rabicho, como nos balões de fala, aponta para a casa.
 */
@Composable
internal fun BoxScope.BalaoDePromocaoSobreACasa(
    geometria: GeometriaTabuleiro,
    promocao: PromocaoPendente,
    aoEscolher: (FiguraPeca) -> Unit,
) {
    val larguraDaPeca = with(LocalDensity.current) { (PECA_NO_BALAO * geometria.casa).toDp() }
    val canto = geometria.cantoDaCasa(promocao.casa.coluna, promocao.casa.fileira)
    val abaixoDaCasa = geometria.fileiraNaTela(promocao.casa.fileira) >= CASAS / 2
    Layout(
        content = {
            SeletorPromocao(promocao.lado, aoEscolher, larguraDaPeca = larguraDaPeca)
            Rabicho(apontaParaCima = abaixoDaCasa, Modifier.size(RABICHO_LARGURA, RABICHO_ALTURA))
        },
        modifier = Modifier.matchParentSize(),
    ) { medidos, restricoes ->
        val livre = restricoes.copy(minWidth = 0, minHeight = 0)
        val balao = medidos[0].measure(livre)
        val rabicho = medidos[1].measure(livre)
        val centro = canto.x + geometria.casa / 2
        val x = (centro - balao.width / 2f).toInt().coerceIn(0, (restricoes.maxWidth - balao.width).coerceAtLeast(0))
        // O balão encosta na borda da casa e o rabicho avança para dentro dela, apontando a casa
        // de promoção (e não a de origem do peão); um terço do rabicho cobre o contorno do balão
        val sobra = rabicho.height / PARTES_DO_RABICHO_DENTRO
        val yBalao =
            if (abaixoDaCasa) {
                (canto.y + geometria.casa).toInt()
            } else {
                (canto.y - balao.height).toInt()
            }.coerceAtLeast(0)
        val yRabicho = if (abaixoDaCasa) yBalao - rabicho.height + sobra else yBalao + balao.height - sobra
        layout(restricoes.maxWidth, restricoes.maxHeight) {
            balao.place(IntOffset(x, yBalao))
            rabicho.place(IntOffset((centro - rabicho.width / 2f).toInt(), yRabicho))
        }
    }
}

private val RABICHO_LARGURA = 22.dp
private val RABICHO_ALTURA = 14.dp

/** Um terço do rabicho fica sobre o contorno do balão, para os dois parecerem uma peça só. */
private const val PARTES_DO_RABICHO_DENTRO = 3

/** Rabicho do balão: triângulo claro com dois lados de nanquim, apontando para a casa. */
@Composable
private fun Rabicho(
    apontaParaCima: Boolean,
    modifier: Modifier = Modifier,
) {
    val traco = with(LocalDensity.current) { Medidas.contorno.toPx() }
    Canvas(modifier) {
        val ponta = if (apontaParaCima) Offset(size.width / 2, 0f) else Offset(size.width / 2, size.height)
        val baseY = if (apontaParaCima) size.height else 0f
        val triangulo =
            Path().apply {
                moveTo(0f, baseY)
                lineTo(ponta.x, ponta.y)
                lineTo(size.width, baseY)
                close()
            }
        drawPath(triangulo, CoresXadrezBruxo.Claro)
        val lados =
            Path().apply {
                moveTo(0f, baseY)
                lineTo(ponta.x, ponta.y)
                lineTo(size.width, baseY)
            }
        drawPath(lados, CoresXadrezBruxo.Tinta, style = Stroke(traco, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Preview
@Composable
private fun PreviaSeletorPromocao() {
    XadrezBruxoTheme {
        SeletorPromocao(LadoPeca.BRANCO, aoEscolher = {})
    }
}

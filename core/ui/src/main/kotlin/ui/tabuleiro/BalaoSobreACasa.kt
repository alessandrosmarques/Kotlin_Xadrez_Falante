package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

private val RABICHO_LARGURA = 22.dp
private val RABICHO_ALTURA = 14.dp

/** Um terço do rabicho fica sobre o contorno do balão, para os dois parecerem uma peça só. */
private const val PARTES_DO_RABICHO_DENTRO = 3

/**
 * Põe um balão sobre a [casa] do tabuleiro (promoção, passo 23; fala da peça, passo 49): abaixo dela
 * quando a casa está na metade de cima da tela, acima quando está na de baixo, e sempre dentro da
 * largura do tabuleiro. Um rabicho aponta para a casa.
 *
 * @param folgaAcima quanto, em casas, o balão sobe além da casa quando fica acima dela: a cabeça
 *   da peça passa da borda de cima da casa, e o balão não pode tapar o rosto.
 */
@Composable
internal fun BoxScope.BalaoSobreACasa(
    geometria: GeometriaTabuleiro,
    casa: CasaTabuleiro,
    folgaAcima: Float = 0f,
    conteudo: @Composable () -> Unit,
) {
    val canto = geometria.cantoDaCasa(casa.coluna, casa.fileira)
    val abaixoDaCasa = geometria.fileiraNaTela(casa.fileira) >= CASAS / 2
    Layout(
        content = {
            conteudo()
            Rabicho(apontaParaCima = abaixoDaCasa, Modifier.size(RABICHO_LARGURA, RABICHO_ALTURA))
        },
        modifier = Modifier.matchParentSize(),
    ) { medidos, restricoes ->
        val livre = restricoes.copy(minWidth = 0, minHeight = 0)
        val balao = medidos[0].measure(livre)
        val rabicho = medidos[1].measure(livre)
        val centro = canto.x + geometria.casa / 2
        val x = (centro - balao.width / 2f).toInt().coerceIn(0, (restricoes.maxWidth - balao.width).coerceAtLeast(0))
        // O balão encosta na borda da casa e o rabicho avança para dentro dela, apontando a casa;
        // um terço do rabicho cobre o contorno do balão
        val sobra = rabicho.height / PARTES_DO_RABICHO_DENTRO
        val yBalao =
            if (abaixoDaCasa) {
                (canto.y + geometria.casa).toInt()
            } else {
                (canto.y - folgaAcima * geometria.casa - balao.height).toInt()
            }.coerceAtLeast(0)
        val yRabicho = if (abaixoDaCasa) yBalao - rabicho.height + sobra else yBalao + balao.height - sobra
        layout(restricoes.maxWidth, restricoes.maxHeight) {
            balao.place(IntOffset(x, yBalao))
            rabicho.place(IntOffset((centro - rabicho.width / 2f).toInt(), yRabicho))
        }
    }
}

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

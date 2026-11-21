package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Largura da casa no desenho das peças (`pecas.js` desenha numa casa de 100 unidades). */
private const val UNIDADES_POR_CASA = 100f

/** A peça ocupa 75 % da casa (doc 13): sobra espaço para a coroa não cobrir a peça de trás. */
const val ESCALA_PECA = 0.75f

/** Altura da base acima do pé da casa, em casas: a peça fica de pé perto da borda de baixo. */
const val APOIO_PECA = 0.1f

/** Proporção largura : altura do componente avulso; cabe o rei com a cruz. */
private const val PROPORCAO_PECA = 100f / 160f

// Sombra de contato do wireframe: elipse 40 × 11, deslocada (4, 2) para a direita e para baixo
private const val SOMBRA_RAIO_X = 40f
private const val SOMBRA_RAIO_Y = 11f
private const val SOMBRA_DX = 4f
private const val SOMBRA_DY = 2f

/**
 * Desenha a peça com a base em [base] e uma casa de [tamanhoCasa] pixels. É o que o tabuleiro
 * chama para cada peça, de trás para a frente. [espelhar] vira a peça (os cavalos da direita
 * olham para o centro). A sombra de contato vem antes, no chão.
 *
 * [opacidade] e [inclinacao] (graus, em torno da base) servem às animações: a peça capturada cai
 * tombando e some (passo 22).
 */
fun DrawScope.desenharPeca(
    desenho: DesenhoPeca,
    base: Offset,
    tamanhoCasa: Float,
    espelhar: Boolean = false,
    opacidade: Float = 1f,
    inclinacao: Float = 0f,
) {
    val k = tamanhoCasa / UNIDADES_POR_CASA * ESCALA_PECA
    drawOval(
        color = CoresXadrezBruxo.SombraDeContato,
        topLeft = Offset(base.x + (SOMBRA_DX - SOMBRA_RAIO_X) * k, base.y + (SOMBRA_DY - SOMBRA_RAIO_Y) * k),
        size = Size(2 * SOMBRA_RAIO_X * k, 2 * SOMBRA_RAIO_Y * k),
        alpha = opacidade,
    )
    withTransform({
        translate(base.x, base.y)
        rotate(inclinacao, pivot = Offset.Zero)
        scale(if (espelhar) -k else k, k, pivot = Offset.Zero)
    }) {
        for (forma in desenho.formas) {
            forma.pintura?.let { drawPath(forma.caminho, it, alpha = opacidade) }
            forma.contorno?.let { drawPath(forma.caminho, CoresXadrezBruxo.Tinta, alpha = opacidade, style = it) }
        }
    }
}

/**
 * Uma peça sozinha, de pé, com a largura do componente valendo uma casa. Para o tabuleiro use
 * [desenharPeca] direto no `Canvas`, que evita um componente por peça.
 */
@Composable
fun PecaXadrezBruxo(
    figura: FiguraPeca,
    lado: LadoPeca,
    modifier: Modifier = Modifier,
    expressao: Expressao = Expressao.doWireframe(figura, lado),
    espelhar: Boolean = false,
    skin: SkinPeca = SkinPeca.CLASSICA,
) {
    val desenho = remember(figura, lado, expressao, skin) { montarDesenho(figura, lado, expressao, skin) }
    Canvas(modifier.aspectRatio(PROPORCAO_PECA)) {
        val casa = size.width
        desenharPeca(desenho, Offset(casa / 2, size.height - APOIO_PECA * casa), casa, espelhar)
    }
}

/**
 * As 12 peças com as expressões do wireframe: pretas em cima, brancas embaixo. É a captura de
 * referência do passo 19 (e, com a [skin], do passo 56).
 */
@Composable
fun GaleriaDePecas(
    modifier: Modifier = Modifier,
    skin: SkinPeca = SkinPeca.CLASSICA,
) {
    Column(
        modifier = modifier.background(CoresXadrezBruxo.Papel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (lado in listOf(LadoPeca.PRETO, LadoPeca.BRANCO)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (figura in FiguraPeca.entries) {
                    PecaXadrezBruxo(figura, lado, Modifier.width(96.dp), skin = skin)
                }
            }
        }
    }
}

@Preview(widthDp = 680)
@Composable
private fun PreviaGaleriaDePecas() {
    XadrezBruxoTheme { GaleriaDePecas() }
}

@Preview(widthDp = 680)
@Composable
private fun PreviaGaleriaBruxaria() {
    XadrezBruxoTheme { GaleriaDePecas(skin = SkinPeca.BRUXARIA) }
}

/** Expressões nos extremos (nervoso, espelhado, triste): segunda captura de referência do passo 19. */
@Composable
fun ExpressoesExtremas(modifier: Modifier = Modifier) {
    Row(
        modifier.background(CoresXadrezBruxo.Papel).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Peão nervoso de braços para cima (o "por que eu sempre vou na frente?!")
        PecaXadrezBruxo(
            FiguraPeca.PEAO,
            LadoPeca.BRANCO,
            Modifier.width(96.dp),
            Expressao(
                olharX = 0.7f,
                olharY = -0.6f,
                sobrancelha = Sobrancelha.PREOCUPADO,
                boca = Boca.O,
                pose = Pose.ACIMA,
                suor = true,
            ),
        )
        PecaXadrezBruxo(FiguraPeca.CAVALO, LadoPeca.PRETO, Modifier.width(96.dp), espelhar = true)
        PecaXadrezBruxo(
            FiguraPeca.REI,
            LadoPeca.PRETO,
            Modifier.width(96.dp),
            Expressao(sobrancelha = Sobrancelha.PREOCUPADO, boca = Boca.TRISTE),
        )
    }
}

@Preview(widthDp = 360)
@Composable
private fun PreviaExpressoesExtremas() {
    XadrezBruxoTheme { ExpressoesExtremas() }
}

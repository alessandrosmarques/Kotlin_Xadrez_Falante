package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.DesenhoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.desenharPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.montarDesenho
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.tremer
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.FonteKalam
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Unidades por casa nos caminhos do tabuleiro, as mesmas das peças (o tremido fica igual). */
private const val UNIDADES = 100f

/** Contorno do tabuleiro: 3 px numa casa de 118 px, como no wireframe. */
private const val TRACO_TABULEIRO = 3f / 118f * UNIDADES

/** A borda frontal se estreita 4 px de cada lado embaixo (casa de 118 px). */
private const val RECUO_BORDA = 4f / 118f

/** Tamanho das letras a–h, em casas (18 px numa casa de 118 px). */
private const val TAMANHO_LETRAS = 18f / 118f

/** Tamanho dos números 1–8, em casas. */
private const val TAMANHO_NUMEROS = 0.17f

/** Os números ficam à esquerda da 1ª coluna, a 0,18 casa da borda. */
private const val DISTANCIA_NUMEROS = 0.18f

/** Meia casa, para achar o centro de uma casa. */
private const val MEIA_CASA = 0.5f

/** Metade das colunas: os cavalos da metade direita viram para olhar para o centro. */
private const val METADE = CASAS / 2

// Coordenadas são notação do xadrez, como a SAN: não são texto de interface a traduzir
private const val LETRAS_DAS_COLUNAS = "abcdefgh"

/**
 * Tabuleiro do XadrezBruxo como no wireframe aprovado (doc 13): vista de cima e neutra, casas
 * quadradas, borda frontal espessa, coordenadas escritas à mão e peças em pé, desenhadas da
 * fileira de trás para a da frente. Ocupa a largura disponível e calcula a altura.
 *
 * @param pecas peças a desenhar, em qualquer ordem.
 * @param girado meia-volta no tabuleiro: as pretas ficam embaixo (modo de 2 jogadores, RF-12).
 */
@Composable
fun Tabuleiro(
    pecas: List<PecaNaCasa>,
    modifier: Modifier = Modifier,
    girado: Boolean = false,
) {
    // Os desenhos das peças e os caminhos tremidos são montados uma vez, não a cada quadro
    val desenhos = remember(pecas) { pecas.associateWith { montarDesenho(it.figura, it.lado, it.expressao) } }
    val moldura = remember { MolduraTabuleiro() }
    val medidor = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val largura = with(LocalDensity.current) { maxWidth.toPx() }
        val geometria = remember(largura, girado) { GeometriaTabuleiro(largura, girado) }
        val densidade = LocalDensity.current
        val rotulos = remember(geometria, medidor, densidade) { Rotulos(medidor, geometria, densidade) }
        Canvas(Modifier.fillMaxWidth().aspectRatio(LARGURA_EM_CASAS / ALTURA_EM_CASAS)) {
            desenharCasas(geometria)
            desenharMoldura(geometria, moldura)
            desenharCoordenadas(geometria, rotulos)
            desenharPecas(geometria, pecas, desenhos)
        }
    }
}

/** Contorno das casas e borda frontal, já tremidos, em unidades de casa × 100. */
private class MolduraTabuleiro {
    private val lado = CASAS * UNIDADES
    private val recuo = RECUO_BORDA * UNIDADES
    private val baixo = lado + ALTURA_BORDA * UNIDADES

    val borda: Path =
        tremer(
            listOf(
                PathNode.MoveTo(0f, lado),
                PathNode.LineTo(lado, lado),
                PathNode.LineTo(lado - recuo, baixo),
                PathNode.LineTo(recuo, baixo),
                PathNode.Close,
            ),
        ).toPath()

    val contorno: Path =
        tremer(
            listOf(
                PathNode.MoveTo(0f, 0f),
                PathNode.LineTo(lado, 0f),
                PathNode.LineTo(lado, lado),
                PathNode.LineTo(0f, lado),
                PathNode.Close,
            ),
        ).toPath()

    val traco = Stroke(width = TRACO_TABULEIRO, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

/** Letras e números medidos uma vez por tamanho de tabuleiro. */
private class Rotulos(
    medidor: TextMeasurer,
    private val geometria: GeometriaTabuleiro,
    private val densidade: Density,
) {
    // O tamanho segue a casa, e não o tamanho de fonte do sistema: a coordenada faz parte do desenho
    private fun estilo(
        casas: Float,
        cor: Color,
    ) = TextStyle(fontFamily = FonteKalam, color = cor, fontSize = with(densidade) { (casas * geometria.casa).toSp() })

    val letras: List<TextLayoutResult> =
        LETRAS_DAS_COLUNAS.map { medidor.measure(it.toString(), estilo(TAMANHO_LETRAS, CoresXadrezBruxo.CasaClara)) }

    val numeros: List<TextLayoutResult> =
        (1..CASAS).map { medidor.measure(it.toString(), estilo(TAMANHO_NUMEROS, CoresXadrezBruxo.Tinta)) }
}

private fun DrawScope.desenharCasas(g: GeometriaTabuleiro) {
    for (fileira in 0 until CASAS) {
        for (coluna in 0 until CASAS) {
            // a1 é casa escura (FIDE 2.1)
            val escura = (coluna + fileira) % 2 == 0
            drawRect(
                color = if (escura) CoresXadrezBruxo.CasaEscura else CoresXadrezBruxo.CasaClara,
                topLeft = g.cantoDaCasa(coluna, fileira),
                size = Size(g.casa, g.casa),
            )
        }
    }
}

private fun DrawScope.desenharMoldura(
    g: GeometriaTabuleiro,
    moldura: MolduraTabuleiro,
) {
    withTransform({
        translate(g.origem.x, g.origem.y)
        scale(g.casa / UNIDADES, g.casa / UNIDADES, pivot = Offset.Zero)
    }) {
        drawPath(moldura.borda, CoresXadrezBruxo.BordaTabuleiro)
        drawPath(moldura.borda, CoresXadrezBruxo.Tinta, style = moldura.traco)
        drawPath(moldura.contorno, CoresXadrezBruxo.Tinta, style = moldura.traco)
    }
}

private fun DrawScope.desenharCoordenadas(
    g: GeometriaTabuleiro,
    rotulos: Rotulos,
) {
    val baseDasCasas = g.origem.y + CASAS * g.casa
    for (colunaNaTela in 0 until CASAS) {
        // Com o tabuleiro girado, a coluna da esquerda é a h
        val letra = rotulos.letras[g.colunaNaTela(colunaNaTela)]
        val centroX = g.origem.x + (colunaNaTela + MEIA_CASA) * g.casa
        val centroY = baseDasCasas + ALTURA_BORDA * g.casa / 2
        drawText(letra, topLeft = Offset(centroX - letra.size.width / 2f, centroY - letra.size.height / 2f))
    }
    for (fileiraNaTela in 0 until CASAS) {
        val numero = rotulos.numeros[g.fileiraNaTela(fileiraNaTela)]
        val centroX = g.origem.x - DISTANCIA_NUMEROS * g.casa
        val centroY = g.origem.y + (CASAS - fileiraNaTela - MEIA_CASA) * g.casa
        drawText(numero, topLeft = Offset(centroX - numero.size.width / 2f, centroY - numero.size.height / 2f))
    }
}

/**
 * Peças da fileira de trás para a da frente (doc 13): a cabeça de quem está na frente cobre o pé
 * de quem está atrás, nunca o contrário. Na mesma fileira, da esquerda para a direita.
 */
private fun DrawScope.desenharPecas(
    g: GeometriaTabuleiro,
    pecas: List<PecaNaCasa>,
    desenhos: Map<PecaNaCasa, DesenhoPeca>,
) {
    val deTrasParaFrente =
        compareByDescending<PecaNaCasa> { g.fileiraNaTela(it.fileira) }.thenBy { g.colunaNaTela(it.coluna) }
    val emOrdem = pecas.sortedWith(deTrasParaFrente)
    for (peca in emOrdem) {
        val desenho = desenhos[peca] ?: continue
        // Os cavalos da metade direita viram para olhar para o centro do tabuleiro
        val espelhar = peca.figura == FiguraPeca.CAVALO && g.colunaNaTela(peca.coluna) >= METADE
        desenharPeca(desenho, g.baseDaPeca(peca.coluna, peca.fileira), g.casa, espelhar)
    }
}

@Preview(widthDp = 540, heightDp = 560)
@Composable
private fun PreviaTabuleiro() {
    XadrezBruxoTheme {
        Tabuleiro(posicaoInicialDoWireframe(), Modifier.background(CoresXadrezBruxo.Papel))
    }
}

@Preview(widthDp = 360, heightDp = 380)
@Composable
private fun PreviaTabuleiroGirado() {
    XadrezBruxoTheme {
        Tabuleiro(posicaoInicialDoWireframe(), Modifier.background(CoresXadrezBruxo.Papel), girado = true)
    }
}

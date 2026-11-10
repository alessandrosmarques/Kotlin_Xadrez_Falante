package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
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

/** Quanto a peça arrastada fica acima do dedo, em casas. */
private const val ALTURA_DO_DEDO = 0.35f

/** Metade das colunas: os cavalos da metade direita viram para olhar para o centro. */
private const val METADE = CASAS / 2

// Coordenadas são notação do xadrez, como a SAN: não são texto de interface a traduzir
private const val LETRAS_DAS_COLUNAS = "abcdefgh"

/**
 * Tabuleiro do XadrezBruxo como no wireframe aprovado (doc 13): vista de cima e neutra, casas
 * quadradas, borda frontal espessa, coordenadas escritas à mão e peças em pé, desenhadas da
 * fileira de trás para a da frente. Ocupa a largura disponível e calcula a altura.
 *
 * O tabuleiro não sabe as regras (doc 04): mostra os [destaques] que recebe e avisa toques e
 * arrastos. Arrastar é "pegar" a peça na origem e "soltar" no destino; enquanto isso a peça segue
 * o dedo. Quem decide o que cada gesto faz é a tela (`:feature:partida`).
 *
 * @param pecas peças a desenhar, em qualquer ordem.
 * @param girado meia-volta no tabuleiro: as pretas ficam embaixo (modo de 2 jogadores, RF-12).
 * @param destaques seleção, destinos, capturas e último lance.
 * @param aoTocar toque numa casa.
 * @param aoPegar início de um arrasto sobre uma casa com peça.
 * @param aoSoltar fim do arrasto: casa de origem e casa onde o dedo saiu (`null` fora do tabuleiro).
 */
@Composable
fun Tabuleiro(
    pecas: List<PecaNaCasa>,
    modifier: Modifier = Modifier,
    girado: Boolean = false,
    destaques: DestaquesTabuleiro = DestaquesTabuleiro(),
    aoTocar: (CasaTabuleiro) -> Unit = {},
    aoPegar: (CasaTabuleiro) -> Unit = {},
    aoSoltar: (origem: CasaTabuleiro, destino: CasaTabuleiro?) -> Unit = { _, _ -> },
) {
    // Os desenhos das peças e os caminhos tremidos são montados uma vez, não a cada quadro
    val desenhos = remember(pecas) { pecas.associateWith { montarDesenho(it.figura, it.lado, it.expressao) } }
    val moldura = remember { MolduraTabuleiro() }
    val medidor = rememberTextMeasurer()
    var arrasto by remember { mutableStateOf<Arrasto?>(null) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val largura = with(LocalDensity.current) { maxWidth.toPx() }
        val geometria = remember(largura, girado) { GeometriaTabuleiro(largura, girado) }
        val densidade = LocalDensity.current
        val rotulos = remember(geometria, medidor, densidade) { Rotulos(medidor, geometria, densidade) }
        val pinceis = remember(geometria) { PinceisDestaque(geometria.casa) }
        val gestos = Gestos(geometria, pecas, aoTocar, aoPegar, aoSoltar) { arrasto = it }
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(LARGURA_EM_CASAS / ALTURA_EM_CASAS)
                .semantics {
                    this[CasaSelecionadaNoTabuleiro] = destaques.selecionada
                    this[DestinosNoTabuleiro] = destaques.destinos + destaques.capturas
                }.toqueEArrasto(gestos),
        ) {
            desenharCasas(geometria)
            desenharDestaquesNasCasas(geometria, destaques, pinceis)
            desenharMoldura(geometria, moldura)
            desenharCoordenadas(geometria, rotulos)
            desenharDestinos(geometria, destaques)
            desenharPecas(geometria, pecas, desenhos, arrasto?.origem)
            desenharCapturas(geometria, destaques, pinceis)
            arrasto?.let { desenharPecaArrastada(geometria, pecas, desenhos, it) }
        }
    }
}

/** Peça sendo arrastada: de onde saiu e onde está o dedo agora. */
internal data class Arrasto(
    val origem: CasaTabuleiro,
    val dedo: Offset,
)

/** O que o tabuleiro precisa saber para tratar toque e arrasto. */
private class Gestos(
    val geometria: GeometriaTabuleiro,
    val pecas: List<PecaNaCasa>,
    val aoTocar: (CasaTabuleiro) -> Unit,
    val aoPegar: (CasaTabuleiro) -> Unit,
    val aoSoltar: (CasaTabuleiro, CasaTabuleiro?) -> Unit,
    val mudarArrasto: (Arrasto?) -> Unit,
) {
    fun temPeca(casa: CasaTabuleiro) = pecas.any { it.coluna == casa.coluna && it.fileira == casa.fileira }
}

// Os gestos leem a versão mais recente do estado (rememberUpdatedState), sem reiniciar o
// pointerInput a cada recomposição, o que perderia um arrasto no meio
@Composable
private fun Modifier.toqueEArrasto(gestos: Gestos): Modifier {
    val atual by rememberUpdatedState(gestos)
    return this
        .pointerInput(Unit) {
            detectTapGestures { ponto -> atual.geometria.casaEm(ponto)?.let { atual.aoTocar(it) } }
        }.pointerInput(Unit) {
            // Gesto próprio em vez de detectDragGestures: ele avisa onde o dedo passou do limiar
            // de movimento, e num arrasto rápido isso já é a casa seguinte. A origem tem de ser a
            // casa onde o dedo encostou
            awaitEachGesture {
                val toque = awaitFirstDown(requireUnconsumed = false)
                val origem =
                    atual.geometria.casaEm(toque.position)?.takeIf { atual.temPeca(it) } ?: return@awaitEachGesture
                val inicio =
                    awaitTouchSlopOrCancellation(toque.id) { mudanca, _ -> mudanca.consume() }
                        ?: return@awaitEachGesture
                var dedo = inicio.position
                atual.mudarArrasto(Arrasto(origem, dedo))
                atual.aoPegar(origem)
                val soltou =
                    drag(inicio.id) { mudanca ->
                        mudanca.consume()
                        dedo = mudanca.position
                        atual.mudarArrasto(Arrasto(origem, dedo))
                    }
                if (soltou) atual.aoSoltar(origem, atual.geometria.casaEm(dedo))
                atual.mudarArrasto(null)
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
 * de quem está atrás, nunca o contrário. Na mesma fileira, da esquerda para a direita. A peça
 * que está sendo arrastada ([arrastada]) sai da casa e é desenhada por último, seguindo o dedo.
 */
private fun DrawScope.desenharPecas(
    g: GeometriaTabuleiro,
    pecas: List<PecaNaCasa>,
    desenhos: Map<PecaNaCasa, DesenhoPeca>,
    arrastada: CasaTabuleiro?,
) {
    val deTrasParaFrente =
        compareByDescending<PecaNaCasa> { g.fileiraNaTela(it.fileira) }.thenBy { g.colunaNaTela(it.coluna) }
    val paradas =
        pecas.filterNot {
            arrastada != null && it.coluna == arrastada.coluna &&
                it.fileira == arrastada.fileira
        }
    for (peca in paradas.sortedWith(deTrasParaFrente)) {
        val desenho = desenhos[peca] ?: continue
        desenharPeca(desenho, g.baseDaPeca(peca.coluna, peca.fileira), g.casa, espelhar(g, peca, peca.coluna))
    }
}

// A peça erguida fica um pouco acima do dedo, para o jogador ver para onde está levando
private fun DrawScope.desenharPecaArrastada(
    g: GeometriaTabuleiro,
    pecas: List<PecaNaCasa>,
    desenhos: Map<PecaNaCasa, DesenhoPeca>,
    arrasto: Arrasto,
) {
    val peca =
        pecas.firstOrNull { it.coluna == arrasto.origem.coluna && it.fileira == arrasto.origem.fileira } ?: return
    val desenho = desenhos[peca] ?: return
    val base = arrasto.dedo + Offset(0f, -ALTURA_DO_DEDO * g.casa)
    desenharPeca(desenho, base, g.casa, espelhar(g, peca, arrasto.origem.coluna))
}

// Os cavalos da metade direita viram para olhar para o centro do tabuleiro
private fun espelhar(
    g: GeometriaTabuleiro,
    peca: PecaNaCasa,
    coluna: Int,
): Boolean = peca.figura == FiguraPeca.CAVALO && g.colunaNaTela(coluna) >= METADE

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

package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.DesenhoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca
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

/** Raio da estrelinha da borda no tema Noite, em casas, e o miolo, em fração do raio. */
private const val RAIO_ESTRELA = 0.065f
private const val MIOLO_ESTRELA = 0.32f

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
 * @param movimento último lance a animar (passo 22): as peças deslizam e a capturada cai.
 * @param animacoesReduzidas sem deslize, queda nem pulinho (configuração do jogador).
 * @param promocao peão esperando a escolha da promoção: mostra o balão com as 4 peças (passo 23).
 * @param aoEscolherPromocao peça escolhida no balão.
 * @param fala a peça que está falando: balão sobre ela, um por vez, nunca junto da promoção (passo 49).
 * @param aoFecharFala o jogador tocou no balão da fala.
 * @param tema as cores das casas e da borda (passo 56); cada peça traz a sua skin.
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
    movimento: MovimentoTabuleiro? = null,
    animacoesReduzidas: Boolean = false,
    promocao: PromocaoPendente? = null,
    aoEscolherPromocao: (FiguraPeca) -> Unit = {},
    fala: FalaNoTabuleiro? = null,
    aoFecharFala: () -> Unit = {},
    tema: TemaTabuleiro = TemaTabuleiro.PAPEL,
) {
    val (desenhos, capturada, sustos) = lembrarDesenhos(pecas, movimento)
    val animacoes = lembrarAnimacoes(movimento, destaques.selecionada, animacoesReduzidas)
    val moldura = remember { MolduraTabuleiro() }
    val cores = tema.cores()
    val camadas = lembrarCamadas()
    val medidor = rememberTextMeasurer()
    var arrasto by remember { mutableStateOf<Arrasto?>(null) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val largura = with(LocalDensity.current) { maxWidth.toPx() }
        val geometria = remember(largura, girado) { GeometriaTabuleiro(largura, girado) }
        val densidade = LocalDensity.current
        val rotulos =
            remember(geometria, medidor, densidade, cores) { Rotulos(medidor, geometria, densidade, cores.letras) }
        val gestos = Gestos(geometria, pecas, aoTocar, aoPegar, aoSoltar) { arrasto = it }
        val pintura =
            remember(geometria, pecas, desenhos, movimento, capturada, destaques, rotulos, cores) {
                Pintura(
                    Cena(geometria, pecas, desenhos, movimento, capturada, destaques.selecionada, sustos),
                    destaques,
                    moldura,
                    rotulos,
                    cores,
                )
            }
        Spacer(
            Modifier
                .fillMaxWidth()
                .aspectRatio(LARGURA_EM_CASAS / ALTURA_EM_CASAS)
                .semantics {
                    this[CasaSelecionadaNoTabuleiro] = destaques.selecionada
                    this[DestinosNoTabuleiro] = destaques.destinos + destaques.capturas
                }.toqueEArrasto(gestos)
                .pintarTabuleiro(pintura, camadas, animacoes) { arrasto },
        )
        promocao?.let { BalaoDePromocaoSobreACasa(geometria, it, aoEscolherPromocao) }
        // Um balão por vez (passo 49): a escolha da promoção vem antes de qualquer fala
        if (promocao == null) fala?.let { BalaoDeFalaSobreACasa(geometria, it, aoFecharFala) }
    }
}

/** O que a pintura usa e que só muda com a posição, o lance, a seleção ou o tamanho. */
private class Pintura(
    val cena: Cena,
    val destaques: DestaquesTabuleiro,
    val moldura: MolduraTabuleiro,
    val rotulos: Rotulos,
    val cores: CoresDoTema,
) {
    val pinceis = PinceisDestaque(cena.g.casa)
}

/** Cache de camadas do tabuleiro, liberado quando o tabuleiro sai da tela. */
@Composable
private fun lembrarCamadas(): CamadasDoTabuleiro {
    val contexto = LocalGraphicsContext.current
    val camadas = remember(contexto) { CamadasDoTabuleiro(contexto) }
    DisposableEffect(camadas) { onDispose { camadas.liberar() } }
    return camadas
}

/**
 * Pinta o tabuleiro. Casas, moldura e cada desenho de peça ficam gravados em [camadas] na GPU e
 * só são regravados quando mudam; a cada quadro só se posicionam as camadas prontas. O progresso
 * das [animacoes] e o [arrastoAtual] são lidos só na fase de desenho: animar não recompõe.
 */
private fun Modifier.pintarTabuleiro(
    pintura: Pintura,
    camadas: CamadasDoTabuleiro,
    animacoes: Animacoes,
    arrastoAtual: () -> Arrasto?,
): Modifier =
    drawBehind {
        val g = pintura.cena.g
        drawLayer(camadas.doFundo(this, g to pintura.cores) { desenharCasas(g, pintura.cores) })
        desenharDestaquesNasCasas(g, pintura.destaques, pintura.pinceis)
        val frente =
            camadas.daFrente(this, g to pintura.rotulos) {
                desenharMoldura(g, pintura.moldura, pintura.cores)
                desenharCoordenadas(g, pintura.rotulos)
            }
        drawLayer(frente)
        desenharDestinos(g, pintura.destaques)
        val arrasto = arrastoAtual()
        desenharPecas(pintura.cena, camadas, arrasto?.origem, animacoes.lance.value, animacoes.salto.value)
        desenharCapturas(g, pintura.destaques, pintura.pinceis)
        arrasto?.let { desenharPecaArrastada(pintura.cena, camadas, it) }
    }

/**
 * Desenhos das [pecas] e o da peça capturada (com cara de susto). Ficam guardados por figura e
 * expressão: depois de um lance só se monta o que mudou, para a animação não perder quadros
 * remontando as 32 peças.
 */
@Composable
private fun lembrarDesenhos(
    pecas: List<PecaNaCasa>,
    movimento: MovimentoTabuleiro?,
): DesenhosDoTabuleiro {
    val cache = remember { HashMap<ChaveDesenho, DesenhoPeca>() }
    val desenhos =
        remember(pecas) { pecas.associateWith { cache.desenho(it.figura, it.lado, it.expressao, it.skin) } }
    // O susto de cada figura em jogo fica pronto antes: a captura não monta nem grava nada no
    // quadro do toque, que é o que mais pesa na animação
    val sustos =
        remember(pecas) {
            pecas.map { Triple(it.figura, it.lado, it.skin) }.distinct().map { (figura, lado, skin) ->
                cache.desenho(figura, lado, Expressao.SUSTO, skin)
            }
        }
    val capturada =
        remember(movimento) {
            movimento?.capturada?.let { cache.desenho(it.figura, it.lado, Expressao.SUSTO, it.skin) }
        }
    return DesenhosDoTabuleiro(desenhos, capturada, sustos)
}

/** Desenhos das peças, o da capturada e os sustos preparados de antemão. */
private data class DesenhosDoTabuleiro(
    val dasPecas: Map<PecaNaCasa, DesenhoPeca>,
    val capturada: DesenhoPeca?,
    val sustos: List<DesenhoPeca>,
)

/** Progresso do lance animado e do pulinho da seleção, de 0 a 1 (1 = parado). */
private class Animacoes(
    val lance: Animatable<Float, AnimationVector1D>,
    val salto: Animatable<Float, AnimationVector1D>,
)

/**
 * Reinicia a animação do lance quando chega um [movimento] novo e o pulinho quando muda a
 * [selecionada]. Com [reduzidas], tudo fica parado no fim.
 */
@Composable
private fun lembrarAnimacoes(
    movimento: MovimentoTabuleiro?,
    selecionada: CasaTabuleiro?,
    reduzidas: Boolean,
): Animacoes {
    val animacoes = remember { Animacoes(Animatable(1f), Animatable(1f)) }
    LaunchedEffect(movimento) {
        animacoes.lance.snapTo(if (movimento == null || reduzidas) 1f else 0f)
        animacoes.lance.animateTo(1f, tween(DURACAO_LANCE_MS, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(selecionada) {
        animacoes.salto.snapTo(if (selecionada == null || reduzidas) 1f else 0f)
        animacoes.salto.animateTo(1f, tween(DURACAO_SALTO_MS))
    }
    return animacoes
}

/** Chave do cache de desenhos: a mesma figura, do mesmo lado, com a mesma expressão e skin. */
private data class ChaveDesenho(
    val figura: FiguraPeca,
    val lado: LadoPeca,
    val expressao: Expressao,
    val skin: SkinPeca,
)

private fun HashMap<ChaveDesenho, DesenhoPeca>.desenho(
    figura: FiguraPeca,
    lado: LadoPeca,
    expressao: Expressao,
    skin: SkinPeca,
): DesenhoPeca = getOrPut(ChaveDesenho(figura, lado, expressao, skin)) { montarDesenho(figura, lado, expressao, skin) }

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

    // Tema Noite: uma estrelinha de quatro pontas entre cada par de letras, no meio da borda
    val estrelas: Path =
        tremer(
            (1 until CASAS).flatMap { i ->
                val x = i * UNIDADES
                val y = lado + ALTURA_BORDA * UNIDADES / 2
                val r = RAIO_ESTRELA * UNIDADES
                val m = r * MIOLO_ESTRELA
                listOf(
                    PathNode.MoveTo(x, y - r),
                    PathNode.LineTo(x + m, y - m),
                    PathNode.LineTo(x + r, y),
                    PathNode.LineTo(x + m, y + m),
                    PathNode.LineTo(x, y + r),
                    PathNode.LineTo(x - m, y + m),
                    PathNode.LineTo(x - r, y),
                    PathNode.LineTo(x - m, y - m),
                    PathNode.Close,
                )
            },
        ).toPath()

    val tracoDasEstrelas = Stroke(width = TRACO_TABULEIRO / 2, join = StrokeJoin.Round)
}

/** Letras e números medidos uma vez por tamanho de tabuleiro. */
private class Rotulos(
    medidor: TextMeasurer,
    private val geometria: GeometriaTabuleiro,
    private val densidade: Density,
    corDasLetras: Color,
) {
    // O tamanho segue a casa, e não o tamanho de fonte do sistema: a coordenada faz parte do desenho
    private fun estilo(
        casas: Float,
        cor: Color,
    ) = TextStyle(fontFamily = FonteKalam, color = cor, fontSize = with(densidade) { (casas * geometria.casa).toSp() })

    val letras: List<TextLayoutResult> =
        LETRAS_DAS_COLUNAS.map { medidor.measure(it.toString(), estilo(TAMANHO_LETRAS, corDasLetras)) }

    val numeros: List<TextLayoutResult> =
        (1..CASAS).map { medidor.measure(it.toString(), estilo(TAMANHO_NUMEROS, CoresXadrezBruxo.Tinta)) }
}

private fun DrawScope.desenharCasas(
    g: GeometriaTabuleiro,
    cores: CoresDoTema,
) {
    for (fileira in 0 until CASAS) {
        for (coluna in 0 until CASAS) {
            // a1 é casa escura (FIDE 2.1)
            val escura = (coluna + fileira) % 2 == 0
            drawRect(
                color = if (escura) cores.casaEscura else cores.casaClara,
                topLeft = g.cantoDaCasa(coluna, fileira),
                size = Size(g.casa, g.casa),
            )
        }
    }
}

private fun DrawScope.desenharMoldura(
    g: GeometriaTabuleiro,
    moldura: MolduraTabuleiro,
    cores: CoresDoTema,
) {
    withTransform({
        translate(g.origem.x, g.origem.y)
        scale(g.casa / UNIDADES, g.casa / UNIDADES, pivot = Offset.Zero)
    }) {
        drawPath(moldura.borda, cores.borda)
        if (cores.estrelas) {
            drawPath(moldura.estrelas, CoresXadrezBruxo.Ouro)
            drawPath(moldura.estrelas, CoresXadrezBruxo.Tinta, style = moldura.tracoDasEstrelas)
        }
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

/** Tudo o que o desenho das peças usa e que só muda com a posição, o lance ou a seleção. */
private class Cena(
    val g: GeometriaTabuleiro,
    val pecas: List<PecaNaCasa>,
    val desenhos: Map<PecaNaCasa, DesenhoPeca>,
    val movimento: MovimentoTabuleiro?,
    val capturada: DesenhoPeca?,
    val selecionada: CasaTabuleiro?,
    val sustos: List<DesenhoPeca>,
) {
    /** Deslocamento que termina na casa da [peca], se ela acabou de andar e deve deslizar. */
    fun deslizando(peca: PecaNaCasa): Deslocamento? =
        movimento?.deslocamentos?.firstOrNull { it.deslizar && mesmaCasa(peca, it.destino) }

    fun mesmaCasa(
        peca: PecaNaCasa,
        casa: CasaTabuleiro?,
    ) = casa != null && peca.coluna == casa.coluna && peca.fileira == casa.fileira
}

/**
 * Peças da fileira de trás para a da frente (doc 13): a cabeça de quem está na frente cobre o pé
 * de quem está atrás, nunca o contrário. Na mesma fileira, da esquerda para a direita.
 *
 * Durante a animação do lance (passo 22) a capturada cai antes de tudo, e as peças que deslizam
 * vêm por último, por cima das outras. A peça arrastada ([arrastada]) sai da casa e é desenhada
 * à parte, seguindo o dedo; a selecionada dá um pulinho.
 */
private fun DrawScope.desenharPecas(
    cena: Cena,
    camadas: CamadasDoTabuleiro,
    arrastada: CasaTabuleiro?,
    progresso: Float,
    salto: Float,
) {
    val g = cena.g
    // Grava os sustos na primeira pintura (depois é só consulta ao cache)
    for (susto in cena.sustos) camadas.daPeca(this, susto, g.casa)
    val animando = progresso < 1f
    if (animando) desenharCapturada(cena, camadas, progresso)
    val deTrasParaFrente =
        compareByDescending<PecaNaCasa> { g.fileiraNaTela(it.fileira) }.thenBy { g.colunaNaTela(it.coluna) }
    val (movendo, paradas) =
        cena.pecas
            .filterNot { cena.mesmaCasa(it, arrastada) }
            .partition { animando && cena.deslizando(it) != null }
    for (peca in paradas.sortedWith(deTrasParaFrente) + movendo) {
        val camada = cena.desenhos[peca]?.let { camadas.daPeca(this, it, cena.g.casa) } ?: continue
        var base = g.baseDaPeca(peca.coluna, peca.fileira)
        cena.deslizando(peca)?.takeIf { animando }?.let { d ->
            base = baseNoDeslize(g.baseDaPeca(d.origem.coluna, d.origem.fileira), base, progresso)
        }
        if (cena.mesmaCasa(peca, cena.selecionada)) base -= Offset(0f, alturaDoSalto(salto, g.casa))
        desenharCamadaDePeca(camada, base, g.casa, espelhar(g, peca, peca.coluna))
    }
}

// A capturada tomba e some, com cara de susto, enquanto a outra chega na casa
private fun DrawScope.desenharCapturada(
    cena: Cena,
    camadas: CamadasDoTabuleiro,
    progresso: Float,
) {
    val peca = cena.movimento?.capturada ?: return
    val camada = cena.capturada?.let { camadas.daPeca(this, it, cena.g.casa) } ?: return
    val queda = quedaDaCapturada(progresso, cena.g.casa)
    val base = cena.g.baseDaPeca(peca.coluna, peca.fileira) + Offset(0f, queda.descida)
    desenharCamadaDePeca(
        camada,
        base,
        cena.g.casa,
        espelhar(cena.g, peca, peca.coluna),
        queda.opacidade,
        queda.inclinacao,
    )
}

// A peça erguida fica um pouco acima do dedo, para o jogador ver para onde está levando
private fun DrawScope.desenharPecaArrastada(
    cena: Cena,
    camadas: CamadasDoTabuleiro,
    arrasto: Arrasto,
) {
    val peca = cena.pecas.firstOrNull { cena.mesmaCasa(it, arrasto.origem) } ?: return
    val camada = cena.desenhos[peca]?.let { camadas.daPeca(this, it, cena.g.casa) } ?: return
    val base = arrasto.dedo + Offset(0f, -ALTURA_DO_DEDO * cena.g.casa)
    desenharCamadaDePeca(camada, base, cena.g.casa, espelhar(cena.g, peca, arrasto.origem.coluna))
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

/** O balão da fala sobre a peça que fala, acima da cabeça dela (passo 49). */
@Composable
private fun BoxScope.BalaoDeFalaSobreACasa(
    geometria: GeometriaTabuleiro,
    fala: FalaNoTabuleiro,
    aoFechar: () -> Unit,
) {
    val largura = with(LocalDensity.current) { (LARGURA_DO_BALAO_EM_CASAS * geometria.casa).toDp() }
    BalaoSobreACasa(geometria, fala.casa, folgaAcima = CABECA_DA_PECA) {
        BalaoDeFala(fala.texto, aoFechar, larguraMaxima = largura)
    }
}

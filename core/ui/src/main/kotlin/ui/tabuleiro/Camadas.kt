package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.IntSize
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.DesenhoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.ESCALA_PECA
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.desenharPeca
import kotlin.math.ceil
import kotlin.math.round

/*
 * Peças em camadas gráficas (passo 22). Desenhar as 32 peças forma por forma a cada quadro custa
 * ~800 caminhos com gradiente e fazia a animação perder quadros no Macrobenchmark. Cada desenho
 * distinto (figura, lado, expressão) é gravado uma vez numa camada com cache na GPU; a cada quadro
 * só se posicionam as camadas prontas. Casas e moldura também ficam gravadas.
 */

/** Caixa da peça em unidades (casa = 100), com folga para braços, cruz do rei, sombra e tremido. */
private const val ESQUERDA = 75f
private const val LARGURA = 150f
private const val ACIMA = 205f
private const val ALTURA = 230f
private const val UNIDADES_POR_CASA = 100f

/** Escala das unidades da peça para pixels, numa casa de [casa] pixels. */
private fun escala(casa: Float) = casa / UNIDADES_POR_CASA * ESCALA_PECA

/**
 * Ponto de apoio da base dentro da camada, em pixels inteiros. Com a base também em pixel inteiro
 * na tela, a textura cai alinhada aos pixels e não fica borrada pela reamostragem.
 */
private fun apoio(casa: Float): Offset {
    val k = escala(casa)
    return Offset(round(ESQUERDA * k), round(ACIMA * k))
}

/**
 * Camadas do tabuleiro, guardadas entre um quadro e outro e entre recomposições: um toque ou um
 * lance não regrava nada; só um desenho novo (a primeira vez que uma expressão aparece) ou outro
 * tamanho de casa. Libere com [liberar] quando o tabuleiro sair da tela.
 */
internal class CamadasDoTabuleiro(private val contexto: GraphicsContext) {
    private val pecas = HashMap<DesenhoPeca, GraphicsLayer>()
    private var casaDasPecas = 0f
    private var fundo: Pair<Any, GraphicsLayer>? = null
    private var frente: Pair<Any, GraphicsLayer>? = null

    /** Camada do [desenho] numa casa de [casa] pixels, gravada na primeira vez que é pedida. */
    fun daPeca(
        escopo: DrawScope,
        desenho: DesenhoPeca,
        casa: Float,
    ): GraphicsLayer {
        if (casa != casaDasPecas) {
            pecas.values.forEach(contexto::releaseGraphicsLayer)
            pecas.clear()
            casaDasPecas = casa
        }
        return pecas.getOrPut(desenho) {
            val k = escala(casa)
            val tamanho = IntSize(ceil(LARGURA * k).toInt(), ceil(ALTURA * k).toInt())
            contexto.createGraphicsLayer().apply {
                // Offscreen: a camada vira textura e só é redesenhada quando é gravada de novo
                compositingStrategy = CompositingStrategy.Offscreen
                record(escopo, escopo.layoutDirection, tamanho) { desenharPeca(desenho, apoio(casa), casa) }
            }
        }
    }

    /** Camada de trás (casas), gravada de novo só quando a [chave] (geometria) muda. */
    fun doFundo(
        escopo: DrawScope,
        chave: Any,
        desenhar: DrawScope.() -> Unit,
    ): GraphicsLayer = gravada(escopo, fundo, chave, desenhar).also { fundo = chave to it }

    /** Camada da frente (moldura e coordenadas), gravada de novo só quando a [chave] muda. */
    fun daFrente(
        escopo: DrawScope,
        chave: Any,
        desenhar: DrawScope.() -> Unit,
    ): GraphicsLayer = gravada(escopo, frente, chave, desenhar).also { frente = chave to it }

    private fun gravada(
        escopo: DrawScope,
        atual: Pair<Any, GraphicsLayer>?,
        chave: Any,
        desenhar: DrawScope.() -> Unit,
    ): GraphicsLayer {
        if (atual != null && atual.first == chave) return atual.second
        atual?.second?.let(contexto::releaseGraphicsLayer)
        val tamanho = IntSize(escopo.size.width.toInt(), escopo.size.height.toInt())
        return contexto.createGraphicsLayer().apply {
            record(escopo, escopo.layoutDirection, tamanho, desenhar)
        }
    }

    /** Devolve todas as camadas ao sistema. */
    fun liberar() {
        (pecas.values + listOfNotNull(fundo?.second, frente?.second)).forEach(contexto::releaseGraphicsLayer)
        pecas.clear()
        fundo = null
        frente = null
    }
}

/**
 * Desenha a peça gravada em [camada] com a base em [base]. [espelhar] vira a peça (cavalos da
 * direita), [inclinacao] a tomba em torno da base e [opacidade] a apaga (peça capturada caindo).
 */
internal fun DrawScope.desenharCamadaDePeca(
    camada: GraphicsLayer,
    base: Offset,
    casa: Float,
    espelhar: Boolean = false,
    opacidade: Float = 1f,
    inclinacao: Float = 0f,
) {
    val apoio = apoio(casa)
    camada.alpha = opacidade
    withTransform({
        translate(round(base.x), round(base.y))
        rotate(inclinacao, pivot = Offset.Zero)
        if (espelhar) scale(-1f, 1f, pivot = Offset.Zero)
        translate(-apoio.x, -apoio.y)
    }) {
        drawLayer(camada)
    }
}

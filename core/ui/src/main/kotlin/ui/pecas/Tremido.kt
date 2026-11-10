package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.PathNode
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sin

/** Amplitude do tremido, em unidades da peça (o filtro do wireframe desloca cerca de ±2 px). */
private const val AMPLITUDE = 1.3f

/** Comprimento máximo de cada pedaço de reta, para que as retas também ondulem. */
private const val PASSO_DA_RETA = 7f

// Frequências e fases do campo de deslocamento: ondas de 25 a 90 unidades, como o
// feTurbulence com baseFrequency 0.035 do wireframe, combinadas para não parecer periódico
private const val F1 = 0.23f
private const val F2 = 0.07f
private const val F3 = 0.06f
private const val F4 = 0.19f
private const val PESO_ONDA_1 = 0.6f
private const val PESO_ONDA_2 = 0.4f
private const val FASE_Y = 1.7f

/** Constante da elipse por quatro curvas de Bézier cúbicas (4/3 · (√2 − 1)). */
private const val KAPPA = 0.5523f

/**
 * Traço tremido de desenho à mão (doc 13), o equivalente do filtro `#tremido` do wireframe
 * (`feDisplacementMap`), que o Compose não tem.
 *
 * Cada ponto do caminho é empurrado por um campo de deslocamento suave e fixo, que depende só da
 * posição. Assim dois caminhos que se tocam continuam se tocando, a peça sai igual em todo quadro
 * e o custo fica todo na montagem do desenho, não na pintura.
 *
 * Trabalha nos nós do caminho (`PathNode`) e não no `Path` pronto: o iterador de `Path` do Compose
 * usa uma biblioteca nativa que não existe nos testes na JVM.
 */
internal fun tremer(nos: List<PathNode>): List<PathNode> = Tremedor().apply { nos.forEach(::seguir) }.tremidos

/** Percorre os nós guardando o ponto atual e o início do contorno (para o fechamento). */
private class Tremedor {
    val tremidos = mutableListOf<PathNode>()
    private var atual = Offset.Zero
    private var inicio = Offset.Zero

    fun seguir(no: PathNode) {
        when (no) {
            is PathNode.MoveTo -> {
                mover(Offset(no.x, no.y))
            }

            is PathNode.LineTo -> {
                reta(Offset(no.x, no.y))
            }

            is PathNode.RelativeLineTo -> {
                reta(atual + Offset(no.dx, no.dy))
            }

            is PathNode.QuadTo -> {
                curva(Offset(no.x2, no.y2), listOf(Offset(no.x1, no.y1)))
            }

            is PathNode.CurveTo -> {
                curva(Offset(no.x3, no.y3), listOf(Offset(no.x1, no.y1), Offset(no.x2, no.y2)))
            }

            // No arco (pálpebra) só as pontas tremem; o arco em si continua redondo
            is PathNode.ArcTo -> {
                atual = Offset(no.arcStartX, no.arcStartY)
                val fim = deslocar(atual)
                tremidos += no.copy(arcStartX = fim.x, arcStartY = fim.y)
            }

            // O fechamento é uma reta de volta ao início: treme como as outras retas
            is PathNode.Close -> {
                reta(inicio)
                tremidos += PathNode.Close
            }

            else -> {
                tremidos += no
            }
        }
    }

    private fun mover(ponto: Offset) {
        atual = ponto
        inicio = ponto
        val tremido = deslocar(ponto)
        tremidos += PathNode.MoveTo(tremido.x, tremido.y)
    }

    private fun reta(para: Offset) {
        atual = retaTremida(tremidos, atual, para)
    }

    /** Curva quadrática (um controle) ou cúbica (dois controles) até [fim]. */
    private fun curva(
        fim: Offset,
        controles: List<Offset>,
    ) {
        atual = fim
        val c = controles.map { deslocar(it) }
        val f = deslocar(fim)
        tremidos +=
            if (c.size == 1) {
                PathNode.QuadTo(c[0].x, c[0].y, f.x, f.y)
            } else {
                PathNode.CurveTo(c[0].x, c[0].y, c[1].x, c[1].y, f.x, f.y)
            }
    }
}

/** Elipse de centro ([cx], [cy]) e raios [rx], [ry] em nós de caminho, para poder tremer. */
internal fun elipse(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
): List<PathNode> {
    val kx = KAPPA * rx
    val ky = KAPPA * ry
    return listOf(
        PathNode.MoveTo(cx + rx, cy),
        PathNode.CurveTo(cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry),
        PathNode.CurveTo(cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy),
        PathNode.CurveTo(cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry),
        PathNode.CurveTo(cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy),
        PathNode.Close,
    )
}

private fun retaTremida(
    nos: MutableList<PathNode>,
    de: Offset,
    para: Offset,
): Offset {
    val pedacos = ceil(hypot(para.x - de.x, para.y - de.y) / PASSO_DA_RETA).toInt().coerceAtLeast(1)
    for (i in 1..pedacos) {
        val ponto = deslocar(de + (para - de) * (i.toFloat() / pedacos))
        nos += PathNode.LineTo(ponto.x, ponto.y)
    }
    return para
}

/** Ponto deslocado pelo campo de tremido. */
private fun deslocar(ponto: Offset): Offset {
    val (x, y) = ponto
    val dx = PESO_ONDA_1 * sin(x * F1 + y * F2) + PESO_ONDA_2 * sin(x * F3 - y * F4)
    val dy = PESO_ONDA_1 * sin(x * F2 - y * F1 + FASE_Y) + PESO_ONDA_2 * sin(y * F3 + x * F4 + FASE_Y)
    return Offset(x + AMPLITUDE * dx, y + AMPLITUDE * dy)
}

package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin

/** Duração do lance animado: curta para não atrasar o jogo (passo 22, no máximo 250 ms). */
const val DURACAO_LANCE_MS = 220

/** Duração do pulinho da peça selecionada. */
const val DURACAO_SALTO_MS = 180

/** Altura do pulinho, em casas. */
private const val ALTURA_SALTO = 0.12f

/** Quanto a peça capturada afunda enquanto cai, em casas. */
private const val QUEDA_CAPTURADA = 0.3f

/** Quanto a peça capturada tomba enquanto cai, em graus. */
private const val TOMBO_CAPTURADA = 24f

/**
 * Uma peça indo de [origem] a [destino]. [deslizar] é falso quando o jogador arrastou a peça:
 * ela já está sob o dedo e não deve voltar para deslizar de novo.
 */
data class Deslocamento(
    val origem: CasaTabuleiro,
    val destino: CasaTabuleiro,
    val deslizar: Boolean = true,
)

/**
 * O que animar depois de um lance (passo 22): as peças que andaram (duas no roque) e a peça
 * capturada, que cai com cara de susto. [numero] diferencia dois lances iguais seguidos, para a
 * animação rodar de novo.
 */
data class MovimentoTabuleiro(
    val deslocamentos: List<Deslocamento>,
    val capturada: PecaNaCasa? = null,
    val numero: Int = 0,
)

/**
 * Base da peça durante o deslize, de [origem] a [destino] com o [progresso] de 0 a 1. A curva
 * de aceleração já vem aplicada no progresso.
 */
internal fun baseNoDeslize(
    origem: Offset,
    destino: Offset,
    progresso: Float,
): Offset = Offset(lerp(origem.x, destino.x, progresso), lerp(origem.y, destino.y, progresso))

/** Altura do pulinho da seleção em pixels: sobe e desce uma vez (meia senoide). */
internal fun alturaDoSalto(
    progresso: Float,
    casa: Float,
): Float = sin(PI.toFloat() * progresso.coerceIn(0f, 1f)) * ALTURA_SALTO * casa

/** Peça capturada caindo: quanto desce, quanto tomba e quanto ainda aparece. */
internal data class Queda(
    val descida: Float,
    val inclinacao: Float,
    val opacidade: Float,
)

/** Queda da peça capturada para o [progresso] do lance. */
internal fun quedaDaCapturada(
    progresso: Float,
    casa: Float,
): Queda {
    val p = progresso.coerceIn(0f, 1f)
    return Queda(descida = p * QUEDA_CAPTURADA * casa, inclinacao = p * TOMBO_CAPTURADA, opacidade = 1f - p)
}

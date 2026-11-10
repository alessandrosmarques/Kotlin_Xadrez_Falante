package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.SemanticsPropertyKey
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo

// Medidas e opacidades de docs/visual/wireframe-partida.html (casa de 124 px)
private const val OPACIDADE_ULTIMO_LANCE = 0.22f
private const val OPACIDADE_SELECAO = 0.55f
private const val OPACIDADE_BOLINHA = 0.5f
private const val RAIO_BOLINHA = 0.14f
private const val TRACO_SELECAO = 3f / 124f
private const val LADO_ANEL = 0.92f
private const val CANTO_ANEL = 0.12f
private const val TRACO_ANEL = 4f / 124f
private const val TRACO_TRACEJADO = 10f / 124f
private const val VAO_TRACEJADO = 7f / 124f

/**
 * Uma casa do tabuleiro, como o xadrez a nomeia: coluna 0 (a) a 7 (h), fileira 0 (1ª) a 7 (8ª).
 * É do `:core:ui`, sem depender das regras; a tela converte da `Casa` do domínio.
 */
data class CasaTabuleiro(
    val coluna: Int,
    val fileira: Int,
) {
    init {
        require(coluna in 0 until CASAS && fileira in 0 until CASAS) { "casa fora do tabuleiro: ($coluna, $fileira)" }
    }
}

/**
 * O que o tabuleiro destaca (passo 21, cores do wireframe da partida):
 *
 * @property selecionada peça escolhida pelo jogador (amarelo).
 * @property destinos casas vazias para onde ela pode ir (bolinhas).
 * @property capturas casas com peça adversária que ela pode capturar (anel vermelho tracejado).
 * @property ultimoLance origem e destino do último lance (azul caneta).
 */
data class DestaquesTabuleiro(
    val selecionada: CasaTabuleiro? = null,
    val destinos: Set<CasaTabuleiro> = emptySet(),
    val capturas: Set<CasaTabuleiro> = emptySet(),
    val ultimoLance: List<CasaTabuleiro> = emptyList(),
)

/** Casa selecionada, exposta na semântica para acessibilidade e testes de UI. */
val CasaSelecionadaNoTabuleiro = SemanticsPropertyKey<CasaTabuleiro?>("CasaSelecionadaNoTabuleiro")

/** Casas para onde a peça selecionada pode ir (destinos e capturas), também na semântica. */
val DestinosNoTabuleiro = SemanticsPropertyKey<Set<CasaTabuleiro>>("DestinosNoTabuleiro")

/** Traços dos destaques, criados uma vez por tamanho de casa (nada é alocado a cada quadro). */
internal class PinceisDestaque(casa: Float) {
    val selecao = Stroke(width = TRACO_SELECAO * casa, join = StrokeJoin.Round)
    val anel =
        Stroke(
            width = TRACO_ANEL * casa,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(TRACO_TRACEJADO * casa, VAO_TRACEJADO * casa)),
        )
}

/** Último lance e seleção pintados nas casas, antes das peças. */
internal fun DrawScope.desenharDestaquesNasCasas(
    g: GeometriaTabuleiro,
    destaques: DestaquesTabuleiro,
    pinceis: PinceisDestaque,
) {
    val tamanho = Size(g.casa, g.casa)
    for (casa in destaques.ultimoLance) {
        drawRect(
            CoresXadrezBruxo.AzulCaneta,
            g.cantoDaCasa(casa.coluna, casa.fileira),
            tamanho,
            alpha = OPACIDADE_ULTIMO_LANCE,
        )
    }
    destaques.selecionada?.let { casa ->
        val canto = g.cantoDaCasa(casa.coluna, casa.fileira)
        drawRect(CoresXadrezBruxo.Ouro, canto, tamanho, alpha = OPACIDADE_SELECAO)
        drawRect(CoresXadrezBruxo.Tinta, canto, tamanho, style = pinceis.selecao)
    }
}

/** Bolinhas nos destinos sem captura; ficam sob as peças, no chão da casa. */
internal fun DrawScope.desenharDestinos(
    g: GeometriaTabuleiro,
    destaques: DestaquesTabuleiro,
) {
    for (casa in destaques.destinos) {
        drawCircle(CoresXadrezBruxo.Tinta, RAIO_BOLINHA * g.casa, centro(g, casa), alpha = OPACIDADE_BOLINHA)
    }
}

/** Anel tracejado nas capturas, por cima da peça que pode ser capturada. */
internal fun DrawScope.desenharCapturas(
    g: GeometriaTabuleiro,
    destaques: DestaquesTabuleiro,
    pinceis: PinceisDestaque,
) {
    val lado = LADO_ANEL * g.casa
    for (casa in destaques.capturas) {
        val c = centro(g, casa)
        drawRoundRect(
            color = CoresXadrezBruxo.Vermelho,
            topLeft = Offset(c.x - lado / 2, c.y - lado / 2),
            size = Size(lado, lado),
            cornerRadius = CornerRadius(CANTO_ANEL * g.casa),
            style = pinceis.anel,
        )
    }
}

private fun centro(
    g: GeometriaTabuleiro,
    casa: CasaTabuleiro,
): Offset = g.cantoDaCasa(casa.coluna, casa.fileira) + Offset(g.casa / 2, g.casa / 2)

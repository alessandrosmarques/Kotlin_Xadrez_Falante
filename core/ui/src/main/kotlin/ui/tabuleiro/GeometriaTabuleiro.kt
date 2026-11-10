package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.ui.geometry.Offset
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.APOIO_PECA

/** Casas por lado. */
internal const val CASAS = 8

/**
 * Margem de cada lado do tabuleiro, em casas. No wireframe a casa tem 118 px e o tabuleiro começa
 * em x = 68 px numa imagem de 1080 px: sobra a mesma margem dos dois lados, e a da esquerda
 * guarda os números das fileiras.
 */
internal const val MARGEM_LATERAL = 68f / 118f

/**
 * Espaço acima da 8ª fileira, em casas: o rei da última fileira, de pé, passa da borda de cima
 * (a cruz chega a 1,42 casa acima da base, que fica 0,1 casa acima do pé da casa).
 */
internal const val ESPACO_ACIMA = 0.6f

/** Altura da borda frontal, em casas (26 px numa casa de 118 px no wireframe). */
internal const val ALTURA_BORDA = 26f / 118f

/** Folga abaixo da borda para o contorno não ser cortado. */
private const val FOLGA_ABAIXO = 0.08f

/** Largura total do componente, em casas. */
internal const val LARGURA_EM_CASAS = CASAS + 2 * MARGEM_LATERAL

/** Altura total do componente, em casas. */
internal const val ALTURA_EM_CASAS = ESPACO_ACIMA + CASAS + ALTURA_BORDA + FOLGA_ABAIXO

/**
 * Onde fica cada casa na tela, para desenhar (passo 20) e para saber em que casa o jogador tocou
 * (passo 21). Vista de cima e neutra (doc 13): casas quadradas e iguais, sem perspectiva.
 *
 * Coluna e fileira são as do xadrez (a1 = 0, 0). Com [girado], o tabuleiro dá meia-volta e as
 * pretas ficam embaixo; as peças continuam em pé.
 *
 * @property casa lado de uma casa, em pixels.
 */
class GeometriaTabuleiro(
    larguraTotal: Float,
    val girado: Boolean = false,
) {
    val casa: Float = larguraTotal / LARGURA_EM_CASAS

    /** Canto superior esquerdo da área das casas. */
    val origem: Offset = Offset(MARGEM_LATERAL * casa, ESPACO_ACIMA * casa)

    /** Coluna na tela (0 = esquerda) da [coluna] do xadrez. */
    fun colunaNaTela(coluna: Int): Int = if (girado) CASAS - 1 - coluna else coluna

    /** Fileira na tela contada de baixo (0 = a de baixo) da [fileira] do xadrez. */
    fun fileiraNaTela(fileira: Int): Int = if (girado) CASAS - 1 - fileira else fileira

    /** Canto superior esquerdo da casa. */
    fun cantoDaCasa(
        coluna: Int,
        fileira: Int,
    ): Offset =
        Offset(
            origem.x + colunaNaTela(coluna) * casa,
            origem.y + (CASAS - 1 - fileiraNaTela(fileira)) * casa,
        )

    /** Ponto onde a base da peça se apoia: centro da casa na horizontal, perto da borda de baixo. */
    fun baseDaPeca(
        coluna: Int,
        fileira: Int,
    ): Offset {
        val canto = cantoDaCasa(coluna, fileira)
        return Offset(canto.x + casa / 2, canto.y + (1 - APOIO_PECA) * casa)
    }

    /**
     * Casa sob o [ponto] da tela, como (coluna, fileira) do xadrez, ou `null` fora das casas.
     * É o que o toque do jogador vai usar no passo 21.
     */
    fun casaEm(ponto: Offset): Pair<Int, Int>? {
        val colunaNaTela = ((ponto.x - origem.x) / casa).toInt()
        val linhaDeCima = ((ponto.y - origem.y) / casa).toInt()
        val dentro = ponto.x >= origem.x && ponto.y >= origem.y && colunaNaTela < CASAS && linhaDeCima < CASAS
        if (!dentro) return null
        val fileiraNaTela = CASAS - 1 - linhaDeCima
        return colunaNaTela(colunaNaTela) to fileiraNaTela(fileiraNaTela)
    }
}

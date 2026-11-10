package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao

/**
 * Lances legais: os pseudo-legais que não deixam o próprio rei em xeque (FIDE 3.9). Isso cobre de
 * uma vez a peça cravada, a saída do xeque (inclusive xeque duplo, em que só o rei pode mexer), o
 * rei que não pode ir para casa atacada e o que não pode fugir na mesma linha do xeque.
 *
 * Cada lance é aplicado e o rei é conferido na posição resultante. É mais simples e seguro do que
 * calcular cravadas à parte; o custo é medido no passo 18.
 */
object GeradorLegal {
    /** Lances legais de quem joga, na mesma ordem estável do [GeradorPseudoLegal]. */
    fun lances(posicao: Posicao): List<Lance> =
        GeradorPseudoLegal.lances(posicao).filter { deixaReiSeguro(posicao, it) }

    /**
     * Lances legais da peça na [origem]. Vazio se a casa estiver vazia ou a peça não for de quem
     * joga: só quem tem a vez faz lance legal.
     */
    fun lancesDa(
        posicao: Posicao,
        origem: Casa,
    ): List<Lance> {
        if (posicao[origem]?.cor != posicao.vez) return emptyList()
        return GeradorPseudoLegal.lancesDa(posicao, origem).filter { deixaReiSeguro(posicao, it) }
    }

    private fun deixaReiSeguro(
        posicao: Posicao,
        lance: Lance,
    ): Boolean = !Ataques.emXeque(posicao.aplicar(lance), posicao.vez)
}

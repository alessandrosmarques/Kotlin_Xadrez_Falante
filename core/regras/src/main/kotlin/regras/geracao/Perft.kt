package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao

/**
 * Perft: conta as posições alcançáveis em exatamente N meios-lances. Comparado com totais
 * conhecidos (wiki Chess Programming), é a prova de que o gerador de lances segue a FIDE em
 * todas as combinações de roque, en passant, promoção, cravada e xeque (passo 14).
 */
object Perft {
    /** Número de posições depois de [profundidade] meios-lances a partir de [posicao]. */
    fun contar(
        posicao: Posicao,
        profundidade: Int,
    ): Long {
        require(profundidade >= 0) { "profundidade não pode ser negativa: $profundidade" }
        if (profundidade == 0) return 1
        val lances = GeradorLegal.lances(posicao)
        // No último nível basta contar os lances, sem aplicar cada um: é o que deixa o perft 5
        // da posição inicial rápido o bastante para o CI
        if (profundidade == 1) return lances.size.toLong()
        return lances.sumOf { contar(posicao.aplicar(it), profundidade - 1) }
    }

    /**
     * Total por lance da raiz (o "divide"), em notação UCI e na ordem do gerador. Quando um total
     * diverge, comparar o divide com o de outro programa mostra qual lance está errado; repetir a
     * partir da posição depois desse lance leva ao erro.
     */
    fun dividir(
        posicao: Posicao,
        profundidade: Int,
    ): Map<String, Long> {
        require(profundidade >= 1) { "o divide precisa de profundidade 1 ou mais: $profundidade" }
        return GeradorLegal.lances(posicao).associate { it.uci to contar(posicao.aplicar(it), profundidade - 1) }
    }
}

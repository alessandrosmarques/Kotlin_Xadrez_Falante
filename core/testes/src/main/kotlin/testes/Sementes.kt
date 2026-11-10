package io.github.alessandrosmarques.xadrezbruxo.testes

import kotlin.random.Random

/**
 * Sementes fixas para testes. Todo teste de personalidade e de fala usa uma delas
 * (doc 15 §11): a mesma semente sempre gera a mesma sequência, então o teste nunca falha às vezes.
 */
object Sementes {
    /** Semente usada quando o teste não precisa de uma específica. */
    const val PADRAO: Long = 20_261_108L

    /** Gerador determinístico a partir de [semente]. */
    fun aleatorio(semente: Long = PADRAO): Random = Random(semente)

    /**
     * [quantidade] sementes diferentes e sempre as mesmas, derivadas de [base]. Serve para
     * repetir um teste com várias partidas sem perder a reprodutibilidade.
     */
    fun varias(
        quantidade: Int,
        base: Long = PADRAO,
    ): List<Long> {
        require(quantidade >= 0) { "quantidade não pode ser negativa: $quantidade" }
        val gerador = Random(base)
        return generateSequence { gerador.nextLong() }.distinct().take(quantidade).toList()
    }
}

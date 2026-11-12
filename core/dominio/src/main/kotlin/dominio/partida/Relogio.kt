package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/**
 * Relógio de xadrez imutável (RF-06). Não lê o tempo sozinho: cada operação recebe o instante
 * [agora] em milissegundos de um relógio monotônico, o que deixa o domínio determinístico e
 * testável sem esperar de verdade (doc 15 §9).
 *
 * Só o tempo de [vez] corre, e só quando [correndoDesde] não é `null`; pausar desconta o que já
 * passou. A recusa de uma peça não mexe aqui: o tempo gasto escolhendo outra é do jogador (Q9).
 *
 * @property restanteBrancasMs tempo das brancas no instante em que o relógio parou ou trocou de vez.
 * @property restantePretasMs idem para as pretas.
 * @property vez lado cujo tempo corre.
 * @property correndoDesde instante em que o tempo de [vez] começou a correr, ou `null` se parado.
 */
data class Relogio(
    val controle: ControleDeTempo,
    val restanteBrancasMs: Long,
    val restantePretasMs: Long,
    val vez: Cor = Cor.BRANCA,
    val correndoDesde: Long? = null,
) {
    init {
        require(controle.temRelogio) { "partida sem relógio não tem Relogio" }
    }

    /** Se o tempo de [vez] está correndo. */
    val correndo: Boolean
        get() = correndoDesde != null

    /** Tempo que resta a [cor] em [agora], nunca negativo. */
    fun restante(
        cor: Cor,
        agora: Long,
    ): Long {
        val base = if (cor == Cor.BRANCA) restanteBrancasMs else restantePretasMs
        val gasto = if (cor == vez) correndoDesde?.let { agora - it } ?: 0L else 0L
        return (base - gasto).coerceAtLeast(0L)
    }

    /** O lado cujo tempo acabou em [agora], ou `null`. */
    fun esgotado(agora: Long): Cor? = vez.takeIf { restante(vez, agora) == 0L }

    /** Começa ou retoma a contagem de [vez]; sem efeito se já corre. */
    fun iniciar(agora: Long): Relogio = if (correndo) this else copy(correndoDesde = agora)

    /** Para a contagem, guardando o tempo já gasto por [vez]. */
    fun pausar(agora: Long): Relogio = descontado(agora).copy(correndoDesde = null)

    /**
     * Depois do lance de [vez]: desconta o tempo gasto, soma o incremento a quem jogou e passa a
     * contagem para o outro lado (FIDE 6.2). Se o relógio estava parado, começa a correr agora.
     */
    fun aposLance(agora: Long): Relogio {
        val descontado = descontado(agora)
        val comIncremento = descontado.somar(vez, controle.incrementoMs)
        return comIncremento.copy(vez = vez.oposta, correndoDesde = agora)
    }

    /**
     * Passa a contagem para [cor] sem incremento, usado ao desfazer: o tempo já gasto não volta,
     * só muda de quem é a vez.
     */
    fun passarPara(
        cor: Cor,
        agora: Long,
    ): Relogio {
        if (cor == vez) return this
        val descontado = descontado(agora)
        return descontado.copy(vez = cor, correndoDesde = if (correndo) agora else null)
    }

    private fun descontado(agora: Long): Relogio {
        val desde = correndoDesde ?: return this
        val restante = restante(vez, agora)
        val novo = if (vez == Cor.BRANCA) copy(restanteBrancasMs = restante) else copy(restantePretasMs = restante)
        return novo.copy(correndoDesde = agora.coerceAtLeast(desde))
    }

    private fun somar(
        cor: Cor,
        ms: Long,
    ): Relogio =
        when (cor) {
            Cor.BRANCA -> copy(restanteBrancasMs = restanteBrancasMs + ms)
            Cor.PRETA -> copy(restantePretasMs = restantePretasMs + ms)
        }

    /** Relógio novo. */
    companion object {
        /** Relógio parado, com o tempo inicial do [controle] para os dois lados e as brancas na vez. */
        fun novo(controle: ControleDeTempo): Relogio = Relogio(controle, controle.inicialMs, controle.inicialMs)
    }
}

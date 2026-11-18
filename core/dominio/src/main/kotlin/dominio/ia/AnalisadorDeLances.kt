package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/**
 * Avalia os lances do jogador para a personalidade (passo 34, doc 07 §5). O domínio só conhece esta
 * interface; a implementação com o Stockfish fica em `:core:motor` e usa um processo só dela, para
 * não atrasar o lance do adversário (ADR-011).
 *
 * A chamada é cancelável: cancelar a coroutine interrompe a análise.
 */
interface AnalisadorDeLances {
    /**
     * Avalia o [lance] jogado na posição atual de [antes] (o estado antes do lance). A
     * profundidade é escolhida pela implementação conforme o aparelho (doc 07 §5).
     */
    suspend fun avaliar(
        antes: EstadoPartida,
        lance: Lance,
    ): Resultado<AvaliacaoDeLance, FalhaDoMotor>

    /** Libera os recursos (o processo de análise) quando a partida sai da tela. */
    fun liberar()
}

/**
 * Quanto um lance perdeu em relação ao melhor da posição (doc 07 §5). As avaliações são do ponto
 * de vista de quem jogou, em centipeões, com mate valendo ±10000.
 *
 * @property melhor avaliação do melhor lance da posição.
 * @property jogado avaliação do lance jogado.
 * @property melhorLance o melhor lance segundo o motor, em UCI, se ele disse.
 * @property profundidade profundidade da busca usada.
 * @property duracaoMs quanto a análise levou, para ajustar a profundidade ao aparelho.
 */
data class AvaliacaoDeLance(
    val melhor: Int,
    val jogado: Int,
    val melhorLance: String?,
    val profundidade: Int,
    val duracaoMs: Long,
) {
    /**
     * A perda em centipeões (CPL): `max(0, melhor − jogado)`. Nunca negativa: um lance não ganha
     * do melhor; quando parece ganhar, é ruído da busca (horizonte diferente das duas buscas).
     */
    val cpl: Int
        get() = (melhor - jogado).coerceAtLeast(0)
}

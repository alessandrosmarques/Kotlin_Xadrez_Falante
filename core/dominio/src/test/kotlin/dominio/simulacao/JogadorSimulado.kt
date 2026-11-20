package io.github.alessandrosmarques.xadrezbruxo.dominio.simulacao

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlin.math.exp
import kotlin.random.Random

/** Valor de cada peça em centipeões (P1, C/B3, T5, D9 do doc 05 §3.3, × 100). */
private val VALOR =
    mapOf(
        TipoPeca.PEAO to 100,
        TipoPeca.CAVALO to 300,
        TipoPeca.BISPO to 300,
        TipoPeca.TORRE to 500,
        TipoPeca.DAMA to 900,
        TipoPeca.REI to 0,
    )

/** Mate vale mais que qualquer material. */
private const val MATE = 100_000

/** Bônus de ocupar o centro, só para os lances calmos não serem todos iguais. */
private const val BONUS_DO_CENTRO = 10

/** Colunas e fileiras do centro estendido (c a f, 3 a 6), contadas de 0. */
private val CENTRO = 2..5

/**
 * Um lance escolhido com as avaliações da posição do ponto de vista de quem jogou, como o
 * analisador do app grava (`Registro.LanceAnalisado`).
 */
data class Escolha(
    val lance: Lance,
    val melhor: Int,
    val jogado: Int,
)

/**
 * Jogador da simulação de balanceamento (passo 45): busca de 2 meios-lances com material e um
 * pouco de centro, sem motor. Não joga bem; o que importa é errar como gente. O sorteio entre os
 * lances segue a diferença para o melhor: com [temperatura] baixa quase sempre joga o melhor que
 * enxerga; com alta, erra mais (CPL maior). O [aleatorio] vem de uma semente: a simulação repete.
 *
 * @param temperatura em centipeões: um lance [temperatura] pior que o melhor tem chance `1/e` da dele.
 */
class JogadorSimulado(
    private val temperatura: Double,
    private val aleatorio: Random,
) {
    /**
     * Escolhe um lance da [posicao] entre os que saem de casas fora de [proibidas] (peças que já
     * recusaram neste lance). `null` se não sobra nenhum.
     */
    fun escolher(
        posicao: Posicao,
        proibidas: Set<Casa> = emptySet(),
    ): Escolha? {
        val todos = GeradorLegal.lances(posicao).map { it to -negamax(posicao.aplicar(it), 1) }
        if (todos.isEmpty()) return null
        val melhor = todos.maxOf { it.second }
        val candidatos = todos.filter { it.first.origem !in proibidas }
        if (candidatos.isEmpty()) return null
        val pesos = candidatos.map { exp((it.second - melhor) / temperatura) }
        var sorteio = aleatorio.nextDouble() * pesos.sum()
        val escolhido =
            candidatos.indices.firstOrNull { i ->
                sorteio -= pesos[i]
                sorteio <= 0
            } ?: candidatos.lastIndex
        val (lance, avaliacao) = candidatos[escolhido]
        return Escolha(lance, melhor, avaliacao)
    }

    /** Avaliação da [posicao] para quem tem a vez, olhando [profundidade] meios-lances à frente. */
    private fun negamax(
        posicao: Posicao,
        profundidade: Int,
    ): Int {
        // Na folha não se gera lance (é o que custa): o mate só é visto um meio-lance antes dela
        if (profundidade == 0) return avaliar(posicao)
        val lances = GeradorLegal.lances(posicao)
        if (lances.isEmpty()) return if (Ataques.emXeque(posicao)) -MATE else 0
        return lances.maxOf { -negamax(posicao.aplicar(it), profundidade - 1) }
    }

    private fun avaliar(posicao: Posicao): Int =
        Casa.TODAS.sumOf { casa ->
            val peca = posicao[casa] ?: return@sumOf 0
            val centro = if (casa.coluna in CENTRO && casa.fileira in CENTRO) BONUS_DO_CENTRO else 0
            val valor = VALOR.getValue(peca.tipo) + centro
            if (peca.cor == posicao.vez) valor else -valor
        }
}

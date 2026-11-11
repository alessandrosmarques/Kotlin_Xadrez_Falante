package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Arbitro
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Situacao
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao

/**
 * Estado imutável de uma partida (doc 04): a posição de onde começou, os lances jogados, a
 * semente dos sorteios e, se acabou, o resultado. Tudo o mais (posição atual, xeque, empates que
 * podem ser pedidos) é derivado daqui.
 *
 * Desfazer não "subtrai" nada: recalcula a partir do histórico (doc 04, RNF-12), por isso o estado
 * guarda os lances e não as posições.
 *
 * @property inicial posição antes do primeiro lance.
 * @property lances lances jogados, em ordem, todos legais a partir de [inicial].
 * @property semente semente dos sorteios da partida (personalidade e falas, doc 15 §9).
 * @property resultado como a partida acabou, ou `null` se continua.
 */
class EstadoPartida private constructor(
    val inicial: Posicao,
    val lances: List<Lance>,
    val semente: Long,
    val resultado: ResultadoPartida?,
    /** Todas as posições, da inicial à atual; calculadas uma vez. */
    val posicoes: List<Posicao>,
) {
    /** Posição atual. */
    val posicao: Posicao
        get() = posicoes.last()

    /** Último lance jogado, ou `null` no começo. */
    val ultimoLance: Lance?
        get() = lances.lastOrNull()

    /** Se o rei de quem joga está em xeque. */
    val emXeque: Boolean
        get() = Ataques.emXeque(posicao)

    /** Se a partida terminou. */
    val acabou: Boolean
        get() = resultado != null

    /** Fim automático e empates que podem ser pedidos agora (FIDE 5, 9). */
    val situacao: Situacao
        get() = Arbitro.avaliar(posicoes)

    /** Estado com mais um [lance] (que o chamador já conferiu) e o [resultado] avaliado depois dele. */
    internal fun comLance(
        lance: Lance,
        resultado: ResultadoPartida?,
    ) = EstadoPartida(inicial, lances + lance, semente, resultado, posicoes + posicao.aplicar(lance))

    /** Mesmo estado com outro [resultado] (abandono, empate combinado ou reivindicado). */
    internal fun comResultado(resultado: ResultadoPartida?) =
        EstadoPartida(inicial, lances, semente, resultado, posicoes)

    override fun equals(other: Any?): Boolean =
        other is EstadoPartida &&
            inicial == other.inicial &&
            lances == other.lances &&
            semente == other.semente &&
            resultado == other.resultado

    override fun hashCode(): Int = listOf(inicial, lances, semente, resultado).hashCode()

    override fun toString(): String = "EstadoPartida(lances=${lances.map { it.uci }}, resultado=$resultado)"

    /** Construção a partir do histórico. */
    companion object {
        /**
         * Estado de [lances] jogados a partir de [inicial], recalculado do zero. O [resultado] não
         * é deduzido: quem chama decide (os casos de uso avaliam o fim a cada lance).
         */
        fun doHistorico(
            inicial: Posicao = Posicao.inicial(),
            lances: List<Lance> = emptyList(),
            semente: Long = 0L,
            resultado: ResultadoPartida? = null,
        ): EstadoPartida =
            EstadoPartida(
                inicial,
                lances.toList(),
                semente,
                resultado,
                lances.runningFold(inicial) { p, l -> p.aplicar(l) },
            )
    }
}

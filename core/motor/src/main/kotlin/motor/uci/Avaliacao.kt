package io.github.alessandrosmarques.xadrezbruxo.motor.uci

/** Valor de um mate em centipeões, para os cálculos de CPL e de dica (doc 07 §5). */
const val MATE_EM_CENTIPEOES = 10_000

/** Avaliação de uma linha do motor, sempre do ponto de vista de quem tem a vez (como no UCI). */
sealed interface Avaliacao {
    /** A avaliação em centipeões; mate vale ±[MATE_EM_CENTIPEOES]. */
    fun emCentipeoes(): Int

    /** Vantagem em centésimos de peão (`score cp`). */
    data class Centipeoes(val valor: Int) : Avaliacao {
        override fun emCentipeoes(): Int = valor
    }

    /**
     * Mate forçado (`score mate`).
     *
     * @property lances lances de quem tem a vez até o mate: positivo, ele dá mate; zero ou
     *   negativo, ele leva (o Stockfish manda `mate 0` quando quem joga já levou mate).
     */
    data class Mate(val lances: Int) : Avaliacao {
        override fun emCentipeoes(): Int = if (lances > 0) MATE_EM_CENTIPEOES else -MATE_EM_CENTIPEOES
    }
}

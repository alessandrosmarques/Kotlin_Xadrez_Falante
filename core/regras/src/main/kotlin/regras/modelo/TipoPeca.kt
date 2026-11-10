package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/**
 * Tipo de peça.
 *
 * @property simboloFen letra do FEN, em minúscula (o FEN usa as iniciais em inglês: `n` é o cavalo).
 */
enum class TipoPeca(val simboloFen: Char) {
    PEAO('p'),
    CAVALO('n'),
    BISPO('b'),
    TORRE('r'),
    DAMA('q'),
    REI('k'),
    ;

    /** Se um peão pode se transformar neste tipo ao chegar à última fileira (FIDE 3.7.5.1). */
    val promovivel: Boolean
        get() = this == CAVALO || this == BISPO || this == TORRE || this == DAMA

    /** Leitura de tipos a partir do FEN. */
    companion object {
        /** Tipo da letra FEN (maiúscula ou minúscula), ou `null` se a letra não for de peça. */
        fun daLetraFen(letra: Char): TipoPeca? = entries.firstOrNull { it.simboloFen == letra.lowercaseChar() }
    }
}

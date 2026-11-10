package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/**
 * Peça do jogo de xadrez: só cor e tipo. A identidade do personagem (quem é esta torre) fica em
 * `:core:personalidade`, porque as regras não precisam dela.
 */
data class Peca(
    val cor: Cor,
    val tipo: TipoPeca,
) {
    /** Letra FEN da peça: maiúscula para as brancas, minúscula para as pretas. */
    val simboloFen: Char
        get() = if (cor == Cor.BRANCA) tipo.simboloFen.uppercaseChar() else tipo.simboloFen

    override fun toString(): String = simboloFen.toString()

    /** Leitura de peças a partir do FEN. */
    companion object {
        /** Peça da letra FEN (`K` = rei branco, `n` = cavalo preto), ou `null` se a letra não for de peça. */
        fun daLetraFen(letra: Char): Peca? {
            val tipo = TipoPeca.daLetraFen(letra) ?: return null
            return Peca(if (letra.isUpperCase()) Cor.BRANCA else Cor.PRETA, tipo)
        }
    }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/** Casas por lado do tabuleiro. */
internal const val LADO = 8

/** Largura de uma fileira no 0x88: 8 casas reais + 8 casas fantasmas à direita. */
internal const val LARGURA_0X88 = 16

/** Tamanho do vetor 0x88 (8 fileiras × 16). */
internal const val TAMANHO_0X88 = LADO * LARGURA_0X88

/** Máscara do 0x88: um índice está fora do tabuleiro quando `indice and 0x88 != 0`. */
private const val MASCARA_FORA = 0x88

private const val COLUNAS = "abcdefgh"

/**
 * Casa do tabuleiro, de a1 a h8, no índice *mailbox* 0x88 (`fileira * 16 + coluna`).
 *
 * O 0x88 deixa 8 casas fantasmas à direita de cada fileira. Somar um deslocamento que sai do
 * tabuleiro cai num índice com o bit 0x08 ou 0x80 ligado, então um único `and 0x88` detecta a
 * saída, sem testar coluna e fileira separadamente. É simples de ler e rápido o bastante para o
 * app (ADR-009).
 *
 * @property indice índice 0x88, sempre de uma casa real.
 */
@JvmInline
value class Casa(val indice: Int) {
    init {
        require(dentro(indice)) { "índice 0x88 fora do tabuleiro: $indice" }
    }

    /** Coluna de 0 (a) a 7 (h). */
    val coluna: Int
        get() = indice and (LADO - 1)

    /** Fileira de 0 (1ª) a 7 (8ª). */
    val fileira: Int
        get() = indice / LARGURA_0X88

    /** Nome algébrico, como `e4`. */
    val nome: String
        get() = "${COLUNAS[coluna]}${fileira + 1}"

    /**
     * Casa a [delta] posições no vetor 0x88 (por exemplo, `+16` sobe uma fileira, `+1` vai uma
     * coluna à direita), ou `null` se sair do tabuleiro.
     */
    fun deslocar(delta: Int): Casa? {
        val destino = indice + delta
        return if (dentro(destino)) Casa(destino) else null
    }

    override fun toString(): String = nome

    /** Fábricas e constantes de [Casa]. */
    companion object {
        /** Casa da [coluna] e da [fileira], ambas de 0 a 7. */
        fun de(
            coluna: Int,
            fileira: Int,
        ): Casa {
            require(coluna in 0 until LADO && fileira in 0 until LADO) {
                "coluna e fileira vão de 0 a 7: ($coluna, $fileira)"
            }
            return Casa(fileira * LARGURA_0X88 + coluna)
        }

        /** Casa do nome algébrico (`e4`), ou `null` se o nome não for de uma casa. */
        fun doNome(nome: String): Casa? {
            if (nome.length != 2) return null
            val coluna = COLUNAS.indexOf(nome[0])
            val fileira = (nome[1].digitToIntOrNull() ?: 0) - 1
            return if (coluna >= 0 && fileira in 0 until LADO) de(coluna, fileira) else null
        }

        /** As 64 casas, de a1 a h8 (fileira por fileira), em ordem estável. */
        val TODAS: List<Casa> = (0 until LADO).flatMap { fileira -> (0 until LADO).map { de(it, fileira) } }

        // A faixa 0..127 sozinha não basta: as casas fantasmas (colunas 8 a 15) também ficam nela.
        // A máscara sozinha também não: 256 passaria por ela.
        private fun dentro(indice: Int): Boolean = indice in 0 until TAMANHO_0X88 && (indice and MASCARA_FORA) == 0
    }
}

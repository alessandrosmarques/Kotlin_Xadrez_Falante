package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/**
 * Letras das peças na notação algébrica. O peão não tem letra.
 *
 * São símbolos de notação, não texto de interface: o PGN exige o inglês (padrão do formato, para
 * que o arquivo abra em qualquer programa), e o português é o que o jogador lê na tela.
 */
enum class IdiomaNotacao(private val letras: Map<TipoPeca, Char>) {
    /** R rei, D dama, T torre, B bispo, C cavalo (passo 16). */
    PORTUGUES(
        mapOf(
            TipoPeca.REI to 'R',
            TipoPeca.DAMA to 'D',
            TipoPeca.TORRE to 'T',
            TipoPeca.BISPO to 'B',
            TipoPeca.CAVALO to 'C',
        ),
    ),

    /** K, Q, R, B, N: o padrão do PGN. */
    INGLES(
        mapOf(
            TipoPeca.REI to 'K',
            TipoPeca.DAMA to 'Q',
            TipoPeca.TORRE to 'R',
            TipoPeca.BISPO to 'B',
            TipoPeca.CAVALO to 'N',
        ),
    ),
    ;

    /** Letra do [tipo], ou `null` para o peão. */
    fun letra(tipo: TipoPeca): Char? = letras[tipo]

    /** Tipo da [letra] neste idioma, ou `null` se não for letra de peça. */
    fun tipo(letra: Char): TipoPeca? = letras.entries.firstOrNull { it.value == letra }?.key

    /** Todas as letras de peça, para montar a expressão de leitura. */
    internal val todasAsLetras: String
        get() = letras.values.joinToString("")
}

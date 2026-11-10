package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/** Cor de uma peça e do lado que joga. */
enum class Cor {
    BRANCA,
    PRETA,
    ;

    /** A outra cor: quem joga depois desta. */
    val oposta: Cor
        get() =
            when (this) {
                BRANCA -> PRETA
                PRETA -> BRANCA
            }
}

package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

/**
 * O visual da peça (passo 56, RF-41): as mesmas formas, expressões e cores do wireframe (peças
 * brancas e pretas), com outros enfeites. Fica no `:core:ui`; o domínio guarda o seu próprio
 * código e a tela converte.
 */
enum class SkinPeca {
    /** A do wireframe aprovado (doc 13). */
    CLASSICA,

    /** Estrela dourada no corpo de cada peça e o peão de chapéu de bruxo. */
    BRUXARIA,
}

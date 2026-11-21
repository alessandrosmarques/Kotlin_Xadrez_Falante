package io.github.alessandrosmarques.xadrezbruxo.dominio.exercito

/**
 * O visual de um personagem (passo 56, RF-41), escolhido por peça ou para o exército inteiro na
 * tela do exército. O desenho fica no `:core:ui`; aqui só o que se grava.
 *
 * @property codigo o valor gravado no banco, estável (doc 08).
 */
enum class SkinDaPeca(val codigo: String) {
    /** A do wireframe aprovado (doc 13). */
    CLASSICA("classica"),

    /** Lavanda e violeta, com estrela no peito e o peão de chapéu de bruxo. */
    BRUXARIA("bruxaria"),
    ;

    /** A skin de cada código gravado. */
    companion object {
        /** A skin do [codigo], ou a clássica se ele não existe (gravado por outra versão). */
        fun doCodigo(codigo: String?): SkinDaPeca = entries.firstOrNull { it.codigo == codigo } ?: CLASSICA
    }
}

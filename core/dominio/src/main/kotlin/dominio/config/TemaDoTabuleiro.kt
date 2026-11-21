package io.github.alessandrosmarques.xadrezbruxo.dominio.config

/**
 * O tema do tabuleiro (passo 56, RF-43), escolhido nas configurações e igual para todos os perfis.
 *
 * @property codigo o valor gravado nas configurações, estável (doc 08).
 */
enum class TemaDoTabuleiro(val codigo: String) {
    /** O do wireframe aprovado: papel creme e grafite. */
    PAPEL("papel"),

    /** Azul-tinta e lilás, com estrelas na borda. */
    NOITE("noite"),
    ;

    /** O tema de cada código gravado. */
    companion object {
        /** O tema do [codigo], ou o de papel se ele não existe (configuração de outra versão). */
        fun doCodigo(codigo: String?): TemaDoTabuleiro = entries.firstOrNull { it.codigo == codigo } ?: PAPEL
    }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

/** Por que um lance em SAN não pôde ser lido na posição. */
sealed interface ErroSan {
    /** Explicação em português, com o texto lido. */
    val mensagem: String

    /** O texto não tem a forma de um lance em SAN. */
    data class Formato(val texto: String) : ErroSan {
        override val mensagem = "'$texto' não é um lance em notação algébrica"
    }

    /** O texto é SAN, mas nenhum lance legal da posição corresponde a ele. */
    data class Ilegal(val texto: String) : ErroSan {
        override val mensagem = "'$texto' não é lance legal nesta posição"
    }

    /** Mais de um lance legal corresponde ao texto, que precisa dizer de onde a peça sai. */
    data class Ambiguo(
        val texto: String,
        val candidatos: List<String>,
    ) : ErroSan {
        override val mensagem = "'$texto' é ambíguo: pode ser ${candidatos.joinToString(", ")}"
    }
}

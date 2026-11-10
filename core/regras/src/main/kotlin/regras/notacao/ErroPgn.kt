package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

/** Por que um PGN não pôde ser importado. [partida] é a posição da partida no arquivo, a partir de 1. */
sealed interface ErroPgn {
    /** Explicação em português, com a partida e o trecho errado. */
    val mensagem: String

    /** O texto não tem nenhuma partida. */
    data object SemPartida : ErroPgn {
        override val mensagem = "o PGN não tem nenhuma partida"
    }

    /** O cabeçalho `FEN` não é um FEN válido. */
    data class FenInvalido(
        val partida: Int,
        val erro: ErroFen,
    ) : ErroPgn {
        override val mensagem = "partida $partida: cabeçalho FEN inválido: ${erro.mensagem}"
    }

    /** O lance número [meioLance] (a partir de 1) não pôde ser lido na posição em que aparece. */
    data class LanceInvalido(
        val partida: Int,
        val meioLance: Int,
        val erro: ErroSan,
    ) : ErroPgn {
        override val mensagem = "partida $partida, meio-lance $meioLance: ${erro.mensagem}"
    }
}

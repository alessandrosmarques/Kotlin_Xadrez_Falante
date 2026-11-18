package io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo

/** O que está errado nos catálogos, com a mensagem para quem vai corrigir o arquivo (doc 15 §6). */
sealed interface ErroCatalogo {
    /** Explicação para quem edita o arquivo. */
    val mensagem: String

    /** O arquivo não está no classpath. */
    data class ArquivoAusente(val caminho: String) : ErroCatalogo {
        override val mensagem: String get() = "catálogo não encontrado em '$caminho'"
    }

    /** O texto não é JSON ou não tem os campos esperados. */
    data class JsonInvalido(
        val arquivo: String,
        val detalhe: String,
    ) : ErroCatalogo {
        override val mensagem: String get() = "$arquivo inválido: $detalhe"
    }

    /** Um valor fora do que o catálogo aceita (id mal formado ou repetido, código desconhecido). */
    data class Invalido(
        val arquivo: String,
        val detalhe: String,
    ) : ErroCatalogo {
        override val mensagem: String get() = "$arquivo: $detalhe"
    }

    /** Um personagem aponta para um sotaque ou temperamento que não existe ou foi aposentado. */
    data class ReferenciaInexistente(
        val personagem: String,
        val campo: String,
        val id: String,
    ) : ErroCatalogo {
        override val mensagem: String
            get() = "elenco.json, $personagem: $campo '$id' não existe no catálogo (ou está inativo)"
    }
}

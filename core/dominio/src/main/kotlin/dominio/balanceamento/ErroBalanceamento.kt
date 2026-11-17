package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

/** O que está errado no `balanceamento.json`, com a mensagem para quem vai corrigir o arquivo. */
sealed interface ErroBalanceamento {
    /** Explicação para quem edita o arquivo. */
    val mensagem: String

    /** O arquivo não está no APK ou no classpath. */
    data class ArquivoAusente(val caminho: String) : ErroBalanceamento {
        override val mensagem: String get() = "balanceamento não encontrado em '$caminho'"
    }

    /** O texto não é JSON ou não tem os campos esperados. */
    data class JsonInvalido(val detalhe: String) : ErroBalanceamento {
        override val mensagem: String get() = "balanceamento.json inválido: $detalhe"
    }

    /** Um valor fora da faixa aceita. */
    data class ForaDaFaixa(
        val campo: String,
        val detalhe: String,
    ) : ErroBalanceamento {
        override val mensagem: String get() = "balanceamento.json, $campo: $detalhe"
    }

    /** A escada da IA está fora de ordem: numeração, força ou tempo. */
    data class EscadaDaIaFora(val detalhe: String) : ErroBalanceamento {
        override val mensagem: String get() = "balanceamento.json, niveis_ia: $detalhe"
    }
}

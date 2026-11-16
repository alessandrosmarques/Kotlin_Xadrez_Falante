package io.github.alessandrosmarques.xadrezbruxo.motor.uci

/** Por que o motor não respondeu, já depois da segunda tentativa (doc 15 §6). */
sealed interface ErroMotor {
    /** Explicação para quem vai investigar (log, relatório de erro); não é texto para o jogador. */
    val mensagem: String

    /** O sistema não executou o binário (APK sem a ABI do aparelho, arquivo ausente). */
    data class NaoIniciou(val causa: String) : ErroMotor {
        override val mensagem: String get() = "o Stockfish não iniciou: $causa"
    }

    /** O processo terminou no meio da conversa, e de novo depois de reiniciado. */
    data object Caiu : ErroMotor {
        override val mensagem: String get() = "o Stockfish terminou no meio da consulta, duas vezes seguidas"
    }

    /** O processo ficou sem responder no prazo (nem ao `stop`), e de novo depois de reiniciado. */
    data object NaoResponde : ErroMotor {
        override val mensagem: String get() = "o Stockfish não respondeu no prazo, duas vezes seguidas"
    }
}

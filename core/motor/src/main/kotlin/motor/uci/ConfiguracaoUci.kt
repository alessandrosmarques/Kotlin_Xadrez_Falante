package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Tabela de transposição do motor em MB (doc 07 §3). */
private const val HASH_MB_PADRAO = 32

/** Teto de threads: o resto dos núcleos fica para a UI (doc 07 §3). */
private const val THREADS_MAXIMAS = 2

/**
 * Parâmetros técnicos do processo e dos prazos do [ClienteUci]. Não são números de jogo: os
 * níveis da IA e os orçamentos de dica ficam no `balanceamento.json` (passo 32).
 *
 * @property threads `setoption name Threads`; padrão `min(2, núcleos / 2)`, no mínimo 1.
 * @property hashMb `setoption name Hash`.
 * @property esperaDaResposta prazo de `uciok` e `readyok`; estourou, o motor está travado.
 * @property folgaDoTempo além do `movetime`, quanto esperar o `bestmove` antes de mandar `stop`.
 * @property prazoPadrao prazo da busca por profundidade ou infinita quando a consulta não traz um.
 * @property esperaDoStop quanto esperar o `bestmove` depois do `stop`; estourou, está travado.
 */
data class ConfiguracaoUci(
    val threads: Int = threadsPadrao(),
    val hashMb: Int = HASH_MB_PADRAO,
    val esperaDaResposta: Duration = 5.seconds,
    val folgaDoTempo: Duration = 2.seconds,
    val prazoPadrao: Duration = 30.seconds,
    val esperaDoStop: Duration = 1.seconds,
) {
    init {
        require(threads > 0) { "threads precisa ser positivo: $threads" }
        require(hashMb > 0) { "hash precisa ser positivo: $hashMb" }
    }

    private companion object {
        fun threadsPadrao(): Int =
            minOf(THREADS_MAXIMAS, Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
    }
}

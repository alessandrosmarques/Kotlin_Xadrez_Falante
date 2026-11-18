package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Uma thread por processo (passo 35, doc 07 §6). Os níveis 1 a 6 escolhem o lance pelo `Skill
 * Level`/`UCI_Elo` e usam o `movetime` inteiro de qualquer jeito: a segunda thread só gastava CPU.
 * No Arquimago ela dava 1 a 2 lances de meio a mais de profundidade, por 2,4 vezes a CPU.
 */
private const val THREADS_PADRAO = 1

/** Tabela de transposição em MB (passo 35): com 32 MB a profundidade é a mesma e o pico cresce 15 MB. */
private const val HASH_MB_PADRAO = 16

/**
 * Parâmetros técnicos do processo e dos prazos do [ClienteUci]. Não são números de jogo: os
 * níveis da IA e os orçamentos de dica ficam no `balanceamento.json` (passo 32).
 *
 * @property threads `setoption name Threads`; padrão 1, medido no passo 35.
 * @property hashMb `setoption name Hash`.
 * @property esperaDaResposta prazo de `uciok` e `readyok`; estourou, o motor está travado.
 * @property folgaDoTempo além do `movetime`, quanto esperar o `bestmove` antes de mandar `stop`.
 * @property prazoPadrao prazo da busca por profundidade ou infinita quando a consulta não traz um.
 * @property esperaDoStop quanto esperar o `bestmove` depois do `stop`; estourou, está travado.
 */
data class ConfiguracaoUci(
    val threads: Int = THREADS_PADRAO,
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
}

package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

/**
 * Fonte de tempo do [Relogio] da partida: milissegundos de um relógio que só anda para a frente
 * (não muda se o usuário acertar a hora do aparelho). No Android é o `SystemClock.elapsedRealtime`;
 * nos testes, o tempo virtual das coroutines.
 */
fun interface RelogioMonotonico {
    /** Instante atual em milissegundos, só para medir intervalos. */
    fun agora(): Long
}

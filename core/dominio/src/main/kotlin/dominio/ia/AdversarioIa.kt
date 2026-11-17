package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/**
 * O adversário controlado pelo computador (RF-10, doc 07). O domínio só conhece esta interface;
 * a implementação com o Stockfish fica em `:core:motor` (doc 04).
 *
 * A chamada pode demorar o tempo de pensar do nível (até ~2 s, RNF-04) e é cancelável: cancelar a
 * coroutine interrompe a busca.
 */
interface AdversarioIa {
    /**
     * O lance do adversário na posição atual de [estado], jogando no [nivel]. O lance devolvido é
     * sempre legal nessa posição: a implementação confere a resposta do motor com as regras.
     */
    suspend fun escolherLance(
        estado: EstadoPartida,
        nivel: NivelIa,
    ): Resultado<Lance, FalhaDoAdversario>

    /** Libera os recursos do adversário (o processo do motor) quando a partida sai da tela. */
    fun liberar()
}

/** Por que o adversário não jogou. A tela oferece tentar de novo (doc 15 §6). */
sealed interface FalhaDoAdversario {
    /** O motor não existe neste aparelho (APK sem a ABI) ou não iniciou. */
    data object Indisponivel : FalhaDoAdversario

    /** O motor caiu ou travou duas vezes seguidas na mesma consulta (RNF-11). */
    data object NaoRespondeu : FalhaDoAdversario

    /** O motor respondeu um lance que não é legal na posição, ou nenhum lance. */
    data object LanceInvalido : FalhaDoAdversario
}

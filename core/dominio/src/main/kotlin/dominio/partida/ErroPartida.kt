package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/** Por que um caso de uso da partida não pôde ser feito. */
sealed interface ErroPartida {
    /** A partida já acabou: não há mais lances nem encerramentos. */
    data object PartidaEncerrada : ErroPartida

    /** O lance não é legal na posição atual. */
    data class LanceIlegal(val lance: Lance) : ErroPartida

    /** A notação UCI [uci] não é nenhum lance legal da posição. */
    data class LanceDesconhecido(val uci: String) : ErroPartida

    /** Não há lance para desfazer. */
    data object NadaParaDesfazer : ErroPartida

    /** O empate pedido não está disponível agora (FIDE 9.2, 9.3). */
    data class EmpateIndisponivel(val reivindicacao: Reivindicacao) : ErroPartida
}

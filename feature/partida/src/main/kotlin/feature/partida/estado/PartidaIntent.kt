package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/** O que o jogador pede na tela da partida (fluxo unidirecional, doc 04). */
sealed interface PartidaIntent {
    /** Jogar o [lance] escolhido no tabuleiro. */
    data class Jogar(val lance: Lance) : PartidaIntent

    /** Desfazer o último lance. */
    data object Desfazer : PartidaIntent

    /** O lado [cor] desiste; no modo local qualquer um dos dois pode desistir. */
    data class Abandonar(val cor: Cor) : PartidaIntent

    /** Os dois jogadores combinam o empate (modo local). */
    data object CombinarEmpate : PartidaIntent

    /** Quem joga pede o empate por 50 lances ou tripla repetição. */
    data class PedirEmpate(val reivindicacao: Reivindicacao) : PartidaIntent

    /** Começar outra partida da posição inicial. */
    data object NovaPartida : PartidaIntent

    /** A tela saiu de vista (app em segundo plano): o relógio para. */
    data object Pausar : PartidaIntent

    /** A tela voltou a ficar visível: o relógio volta a correr se a partida continua. */
    data object Retomar : PartidaIntent
}

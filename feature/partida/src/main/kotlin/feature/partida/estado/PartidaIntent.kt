package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/** O que o jogador pede na tela da partida (fluxo unidirecional, doc 04). */
sealed interface PartidaIntent {
    /** Jogar o [lance] escolhido no tabuleiro. */
    data class Jogar(val lance: Lance) : PartidaIntent

    /** Desfazer o último lance. */
    data object Desfazer : PartidaIntent

    /** O lado [cor] desiste; no modo local qualquer um dos dois pode, contra a IA só o jogador. */
    data class Abandonar(val cor: Cor) : PartidaIntent

    /** Os dois jogadores combinam o empate (modo local). */
    data object CombinarEmpate : PartidaIntent

    /** Quem joga pede o empate por 50 lances ou tripla repetição. */
    data class PedirEmpate(val reivindicacao: Reivindicacao) : PartidaIntent

    /** Começar outra partida da posição inicial. */
    data object NovaPartida : PartidaIntent

    /** Pedir de novo o lance do computador depois de uma falha do motor (passo 33). */
    data object TentarDeNovo : PartidaIntent

    /**
     * O jogador selecionou a peça na [casa] (ou soltou a seleção, com `null`). A peça tocada pode
     * oferecer uma dica sozinha (RF-30), e o botão "Dica" passa a pedir a ela.
     */
    data class SelecionarPeca(val casa: Casa?) : PartidaIntent

    /** O botão "Dica": a peça selecionada aconselha, ou a mais sábia se nenhuma estiver (passo 41). */
    data object PedirDica : PartidaIntent

    /** O jogador tocou no balão de fala: ele fecha (passo 49). */
    data object FecharBalao : PartidaIntent

    /** O jogador tocou no balão da primeira partida guiada: vem o próximo passo (passo 52). */
    data object AvancarGuia : PartidaIntent

    /** O jogador pulou a primeira partida guiada. */
    data object PularGuia : PartidaIntent

    /** A tela saiu de vista (app em segundo plano): o relógio para. */
    data object Pausar : PartidaIntent

    /** A tela voltou a ficar visível: o relógio volta a correr se a partida continua. */
    data object Retomar : PartidaIntent
}

package io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa

/** O que muda a confiança das peças de um exército (doc 05 §2.3). */
sealed interface EventoDeConfianca {
    /** A [peca] jogou um lance que perdeu [cpl] centipeões em relação ao melhor (passo 34). */
    data class LanceAvaliado(
        val peca: IdPersonagem,
        val cpl: Int,
    ) : EventoDeConfianca {
        init {
            require(cpl >= 0) { "CPL nunca é negativo: $cpl" }
        }
    }

    /** A [peca] recusou, o jogador insistiu e ela cedeu: jogou contrariada (doc 05 §2.5). */
    data class CedeuAInsistencia(val peca: IdPersonagem) : EventoDeConfianca

    /** O jogador seguiu a dica da peça [quemDeu]. */
    data class DicaSeguida(val quemDeu: IdPersonagem) : EventoDeConfianca

    /**
     * O jogador ignorou a dica da peça [quemDeu] e jogou outro lance.
     *
     * @property diferenca quanto o lance jogado foi pior que o da dica, em centipeões (negativo se
     *   foi melhor).
     */
    data class DicaIgnorada(
        val quemDeu: IdPersonagem,
        val diferenca: Int,
    ) : EventoDeConfianca

    /**
     * Uma peça foi entregue à toa: depois de alguns lances a avaliação caiu sem recuperar material
     * ([ModeloDeConfianca.classificarSacrificio]). As vizinhas da [casaDaCaptura] sentem mais.
     */
    data class SacrificioAToa(val casaDaCaptura: Casa) : EventoDeConfianca

    /** Uma peça foi capturada sem a avaliação cair: o sacrifício valeu, e todas ganham um pouco. */
    data object SacrificioComProposito : EventoDeConfianca

    /** A partida acabou com [desfecho], do ponto de vista deste exército. */
    data class FimDaPartida(val desfecho: Desfecho) : EventoDeConfianca
}

/** Como a partida acabou para o exército (doc 05 §2.3). */
enum class Desfecho {
    VITORIA,
    EMPATE,
    DERROTA,

    /** O próprio jogador desistiu: dói mais que perder lutando. */
    ABANDONO,
}

/** O que uma captura foi para quem perdeu a peça (doc 05 §2.3). */
enum class Sacrificio {
    /** A avaliação caiu e o material não voltou. */
    A_TOA,

    /** A avaliação não caiu (ou melhorou). */
    COM_PROPOSITO,
}

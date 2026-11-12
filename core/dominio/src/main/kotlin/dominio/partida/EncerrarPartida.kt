package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Arbitro
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/** Como o jogador encerra a partida antes do fim no tabuleiro. */
sealed interface Encerramento {
    /** O lado [cor] desiste (FIDE 5.1.2). */
    data class Abandonar(val cor: Cor) : Encerramento

    /** Os dois lados combinam o empate (FIDE 9.1; só no modo local, passo 26). */
    data object EmpateCombinado : Encerramento

    /** Quem joga pede o empate por 50 lances ou tripla repetição (FIDE 9.2, 9.3). */
    data class Reivindicar(val reivindicacao: Reivindicacao) : Encerramento

    /** O relógio do lado [cor] chegou a zero (FIDE 6.9). */
    data class TempoEsgotado(val cor: Cor) : Encerramento
}

/** Encerra a partida por abandono, empate combinado, empate pedido ou tempo esgotado. */
class EncerrarPartida {
    /** Estado com o resultado, ou erro se a partida já acabou ou o empate pedido não vale agora. */
    operator fun invoke(
        estado: EstadoPartida,
        encerramento: Encerramento,
    ): Resultado<EstadoPartida, ErroPartida> {
        if (estado.acabou) return Resultado.Falha(ErroPartida.PartidaEncerrada)
        val resultado =
            when (encerramento) {
                is Encerramento.Abandonar -> {
                    ResultadoPartida.Abandono(encerramento.cor)
                }

                Encerramento.EmpateCombinado -> {
                    ResultadoPartida.Empate(MotivoEmpate.ACORDO)
                }

                is Encerramento.TempoEsgotado -> {
                    val outro = encerramento.cor.oposta
                    if (Arbitro.podeDarMate(estado.posicao, outro)) {
                        ResultadoPartida.TempoEsgotado(encerramento.cor)
                    } else {
                        ResultadoPartida.Empate(MotivoEmpate.TEMPO_SEM_MATERIAL)
                    }
                }

                is Encerramento.Reivindicar -> {
                    val pedido = encerramento.reivindicacao
                    if (pedido !in estado.situacao.reivindicacoes) {
                        return Resultado.Falha(ErroPartida.EmpateIndisponivel(pedido))
                    }
                    ResultadoPartida.Empate(motivoDo(pedido))
                }
            }
        return Resultado.Sucesso(estado.comResultado(resultado))
    }

    private fun motivoDo(reivindicacao: Reivindicacao) =
        when (reivindicacao) {
            Reivindicacao.CINQUENTA_LANCES -> MotivoEmpate.CINQUENTA_LANCES
            Reivindicacao.REPETICAO_TRIPLA -> MotivoEmpate.REPETICAO_TRIPLA
        }
}

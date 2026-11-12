package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen

/** Por que uma partida gravada não pôde ser refeita. */
sealed interface ErroRetomada {
    /** A posição inicial gravada não é um FEN válido. */
    data class FenInvalido(val fen: String) : ErroRetomada

    /** O lance de índice [indice] não é legal onde foi gravado (dado corrompido). */
    data class LanceInvalido(
        val indice: Int,
        val uci: String,
    ) : ErroRetomada
}

/**
 * Refaz o [EstadoPartida] de uma [PartidaSalva] (RF-07): joga cada lance gravado pelo mesmo
 * [JogarLance] do jogo, o que confere a legalidade e recalcula o fim automático. Um fim que não
 * vem do tabuleiro (desistência, empate combinado ou pedido, tempo) é o gravado.
 */
class RetomarPartida(private val jogarLance: JogarLance = JogarLance()) {
    /** Estado da partida gravada, ou o erro se o registro não bate com as regras. */
    operator fun invoke(salva: PartidaSalva): Resultado<EstadoPartida, ErroRetomada> {
        val inicial =
            Fen.ler(salva.fenInicial).valorOuNull()
                ?: return Resultado.Falha(ErroRetomada.FenInvalido(salva.fenInicial))
        var estado = EstadoPartida.doHistorico(inicial, semente = salva.semente)
        salva.lances.forEachIndexed { indice, uci ->
            estado =
                jogarLance(estado, uci).valorOuNull() ?: return Resultado.Falha(ErroRetomada.LanceInvalido(indice, uci))
        }
        // Mate, afogamento etc. já saíram dos lances; o resto do fim vem do que foi gravado
        val final = if (estado.acabou || salva.resultado == null) estado else estado.comResultado(salva.resultado)
        return Resultado.Sucesso(final)
    }
}

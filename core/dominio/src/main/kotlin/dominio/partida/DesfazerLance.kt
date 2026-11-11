package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado

/**
 * Desfaz o último lance recalculando tudo a partir do histórico (doc 04, RNF-12): o estado
 * resultante é igual ao que existia antes do lance, inclusive sem resultado se o lance tinha dado
 * mate. Desfazer depois de um abandono ou empate combinado também reabre a partida.
 */
class DesfazerLance {
    /** Estado sem o último lance, ou erro se não há lance. */
    operator fun invoke(estado: EstadoPartida): Resultado<EstadoPartida, ErroPartida> {
        if (estado.lances.isEmpty()) return Resultado.Falha(ErroPartida.NadaParaDesfazer)
        val anterior = EstadoPartida.doHistorico(estado.inicial, estado.lances.dropLast(1), estado.semente)
        // O fim automático só depende das posições: reavaliar garante o mesmo estado de antes
        val fim = anterior.situacao.fim?.let { ResultadoPartida.de(it) }
        return Resultado.Sucesso(anterior.comResultado(fim))
    }
}

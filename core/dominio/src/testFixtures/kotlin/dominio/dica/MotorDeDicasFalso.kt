package io.github.alessandrosmarques.xadrezbruxo.dominio.dica

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.LinhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.PedidoDeDica
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal

/**
 * Motor de dicas de mentira (test fixtures do `:core:dominio`): responde com os lances legais
 * permitidos pelo pedido, na ordem do gerador, com avaliação decrescente, ou com o que [linhasDe]
 * mandar. Guarda os pedidos para o teste conferir o `searchmoves`, a profundidade e o `MultiPV`.
 */
class MotorDeDicasFalso(private val linhasDe: ((EstadoPartida, PedidoDeDica) -> List<LinhaDoMotor>)? = null) :
    MotorDeDicas {
    /** Os pedidos recebidos, em ordem. */
    val pedidos = mutableListOf<PedidoDeDica>()

    /** Com uma falha aqui, toda análise falha com ela. */
    var falha: FalhaDoMotor? = null

    override suspend fun analisar(
        estado: EstadoPartida,
        pedido: PedidoDeDica,
    ): Resultado<List<LinhaDoMotor>, FalhaDoMotor> {
        pedidos += pedido
        falha?.let { return Resultado.Falha(it) }
        val linhas =
            linhasDe?.invoke(estado, pedido)
                ?: GeradorLegal
                    .lances(estado.posicao)
                    .filter { pedido.lancesProcurados.isEmpty() || it in pedido.lancesProcurados }
                    .take(pedido.multipv)
                    .mapIndexed { i, lance -> LinhaDoMotor(lance, -i * 10, listOf(lance)) }
        return Resultado.Sucesso(linhas)
    }
}

package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import kotlinx.coroutines.CompletableDeferred

/**
 * Analisador de mentira para os testes de ViewModel e de tela (test fixtures do `:core:dominio`):
 * dá a cada lance o CPL que [cplDe] mandar (o padrão é o índice do lance vezes 10, para o teste
 * saber de qual lance veio cada número).
 *
 * Com [segurar] ligado, cada pedido espera até [soltar], para o teste cancelar no meio.
 */
class AnalisadorFalso(
    private val cplDe: (antes: EstadoPartida, lance: Lance) -> Int = { antes, _ -> antes.lances.size * 10 },
) : AnalisadorDeLances {
    /** Se os pedidos esperam [soltar] antes de responder. */
    var segurar = false

    private var portao = CompletableDeferred<Unit>()

    /** Os lances pedidos, em UCI, na ordem, inclusive os cancelados. */
    val pedidos = mutableListOf<String>()

    /** Quantas vezes [liberar] foi chamado. */
    var liberacoes = 0
        private set

    override suspend fun avaliar(
        antes: EstadoPartida,
        lance: Lance,
    ): Resultado<AvaliacaoDeLance, FalhaDoMotor> {
        pedidos += lance.uci
        if (segurar) portao.await()
        return Resultado.Sucesso(
            AvaliacaoDeLance(cplDe(antes, lance), 0, melhorLance = null, profundidade = 1, duracaoMs = 0),
        )
    }

    /** Deixa os pedidos que estão esperando responderem (e os próximos, até segurar de novo). */
    fun soltar() {
        segurar = false
        portao.complete(Unit)
        portao = CompletableDeferred()
    }

    override fun liberar() {
        liberacoes++
    }
}

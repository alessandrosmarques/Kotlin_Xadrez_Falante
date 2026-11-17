package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import kotlinx.coroutines.CompletableDeferred

/**
 * Adversário de mentira para os testes de ViewModel e de tela (test fixtures do `:core:dominio`):
 * joga o primeiro lance legal (ordem estável do gerador), ou o que [escolher] mandar.
 *
 * Com [segurar] ligado, cada pedido fica esperando até [soltar], para o teste ver o estado
 * "pensando" e cancelar no meio.
 *
 * @param escolher decide a resposta; o padrão é o primeiro lance legal.
 */
class AdversarioFalso(
    private val escolher: (EstadoPartida) -> Resultado<Lance, FalhaDoAdversario> = { estado ->
        Resultado.Sucesso(GeradorLegal.lances(estado.posicao).first())
    },
) : AdversarioIa {
    /** Se os pedidos esperam [soltar] antes de responder. */
    var segurar = false

    private var portao = CompletableDeferred<Unit>()

    /** Quantos pedidos chegaram, inclusive os cancelados. */
    var pedidos = 0
        private set

    /** O nível do último pedido. */
    var ultimoNivel: NivelIa? = null
        private set

    /** Quantas vezes [liberar] foi chamado. */
    var liberacoes = 0
        private set

    /** A próxima resposta, no lugar de [escolher] (uma vez só). */
    var proximaFalha: FalhaDoAdversario? = null

    override suspend fun escolherLance(
        estado: EstadoPartida,
        nivel: NivelIa,
    ): Resultado<Lance, FalhaDoAdversario> {
        pedidos++
        ultimoNivel = nivel
        if (segurar) portao.await()
        proximaFalha?.let {
            proximaFalha = null
            return Resultado.Falha(it)
        }
        return escolher(estado)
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

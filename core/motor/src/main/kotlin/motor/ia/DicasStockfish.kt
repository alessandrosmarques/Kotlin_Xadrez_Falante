package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.MotorDeDicas
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConsultaUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.InfoUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.LimiteBusca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.LinhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.PedidoDeDica
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import kotlin.time.Duration.Companion.seconds

/**
 * Orçamento da dica (RNF-04, doc 07 §5): no prazo o cliente manda `stop` e a dica sai com o
 * melhor resultado parcial.
 */
private val PRAZO_DA_DICA = 1.seconds

/**
 * Dicas com o Stockfish em força total (passo 41, doc 07 §5): `go depth <d> searchmoves <lances>`
 * com o `MultiPV` do nível de sabedoria. Usa o [cliente] do processo da análise (ADR-011), que
 * fica livre enquanto o jogador pensa; a fila do cliente põe a dica depois da análise em curso.
 *
 * As linhas voltam como lances legais: um lance da variante que não é legal (resposta estranha do
 * motor) corta a variante ali, e uma linha cujo primeiro lance não é legal é descartada.
 */
class DicasStockfish(private val cliente: ClienteUci) : MotorDeDicas {
    override suspend fun analisar(
        estado: EstadoPartida,
        pedido: PedidoDeDica,
    ): Resultado<List<LinhaDoMotor>, FalhaDoMotor> {
        val consulta =
            ConsultaUci(
                fen = Fen.escrever(estado.inicial),
                lances = estado.lances.map { it.uci },
                limite = LimiteBusca.Profundidade(pedido.profundidade),
                prazo = PRAZO_DA_DICA,
                // As opções ficam no processo: manda todas, com o MultiPV do nível por cima
                opcoes = opcoesDeForca(ForcaIa.Total) + ("MultiPV" to pedido.multipv.toString()),
                lancesProcurados = pedido.lancesProcurados.map { it.uci },
            )
        val busca = cliente.buscar(consulta).ouFalha { return it }
        return Resultado.Sucesso(busca.linhas.mapNotNull { linhaDe(estado.posicao, it) })
    }

    private fun linhaDe(
        posicao: Posicao,
        info: InfoUci,
    ): LinhaDoMotor? {
        val variante = mutableListOf<Lance>()
        var atual = posicao
        for (uci in info.variante) {
            val lance = GeradorLegal.lances(atual).firstOrNull { it.uci == uci } ?: break
            variante += lance
            atual = atual.aplicar(lance)
        }
        val primeiro = variante.firstOrNull() ?: return null
        return LinhaDoMotor(primeiro, info.avaliacao.emCentipeoes(), variante)
    }
}

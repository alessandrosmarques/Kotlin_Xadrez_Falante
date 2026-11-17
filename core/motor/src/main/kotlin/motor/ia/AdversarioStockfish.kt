package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoAdversario
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ErroMotor
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * O adversário do modo contra a IA (passo 33) jogando com o Stockfish pelo [cliente].
 *
 * A posição vai ao motor como o FEN inicial reescrito pelas regras (`Fen.escrever`), mais os
 * lances em UCI: nada que veio do banco ou de outro lugar chega ao processo sem passar pelo
 * parser (auditoria de 17/11/2026). A resposta também não é aceita às cegas: o `bestmove` precisa
 * ser um lance legal da posição, senão vira [FalhaDoAdversario.LanceInvalido].
 *
 * @param escopo onde [liberar] encerra o processo; vive enquanto o app vive.
 */
class AdversarioStockfish(
    private val cliente: ClienteUci,
    private val escopo: CoroutineScope,
) : AdversarioIa {
    override suspend fun escolherLance(
        estado: EstadoPartida,
        nivel: NivelIa,
    ): Resultado<Lance, FalhaDoAdversario> {
        val consulta = consultaDoNivel(nivel, Fen.escrever(estado.inicial), estado.lances.map { it.uci })
        return when (val resposta = cliente.buscar(consulta)) {
            is Resultado.Falha -> {
                Resultado.Falha(falhaDo(resposta.erro))
            }

            is Resultado.Sucesso -> {
                val uci = resposta.valor.melhorLance
                val lance = GeradorLegal.lances(estado.posicao).firstOrNull { it.uci == uci }
                if (lance == null) Resultado.Falha(FalhaDoAdversario.LanceInvalido) else Resultado.Sucesso(lance)
            }
        }
    }

    override fun liberar() {
        escopo.launch { cliente.encerrar() }
    }

    private fun falhaDo(erro: ErroMotor): FalhaDoAdversario =
        when (erro) {
            is ErroMotor.NaoIniciou -> FalhaDoAdversario.Indisponivel
            ErroMotor.Caiu, ErroMotor.NaoResponde -> FalhaDoAdversario.NaoRespondeu
        }
}

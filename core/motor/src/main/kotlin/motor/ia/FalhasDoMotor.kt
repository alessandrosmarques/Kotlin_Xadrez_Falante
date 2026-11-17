package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ErroMotor
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado

/** O erro do cliente UCI como falha do domínio, igual para o adversário e para a análise. */
internal fun ErroMotor.paraFalha(): FalhaDoMotor =
    when (this) {
        is ErroMotor.NaoIniciou -> FalhaDoMotor.Indisponivel
        ErroMotor.Caiu, ErroMotor.NaoResponde -> FalhaDoMotor.NaoRespondeu
    }

/**
 * O valor da busca, ou executa [saida] com a falha já traduzida para o domínio. Para encadear as
 * buscas sem aninhar `when`: `val busca = cliente.buscar(consulta).ouFalha { return it }`.
 */
internal inline fun <T> Resultado<T, ErroMotor>.ouFalha(saida: (Resultado.Falha<FalhaDoMotor>) -> Nothing): T =
    when (this) {
        is Resultado.Sucesso -> valor
        is Resultado.Falha -> saida(Resultado.Falha(erro.paraFalha()))
    }

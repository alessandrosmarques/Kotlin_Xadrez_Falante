package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConsultaUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.LimiteBusca

/**
 * A consulta UCI que faz o motor jogar no nível [nivel] (doc 07 §4) a partir de [fen] com
 * [lances] já jogados.
 *
 * Traz **todas** as opções de força, porque o processo guarda as da consulta anterior
 * (`ConsultaUci.opcoes`): sem isso, o lance da IA herdaria o `MultiPV` de uma dica ou o limite
 * de Elo de outro nível. O tempo é `go movetime`; a profundidade não limita, porque com
 * `Skill Level` o Stockfish escolhe o lance na profundidade `1 + nível` e segue buscando só
 * para a avaliação.
 */
fun consultaDoNivel(
    nivel: NivelIa,
    fen: String,
    lances: List<String> = emptyList(),
): ConsultaUci =
    ConsultaUci(
        fen = fen,
        lances = lances,
        limite = LimiteBusca.TempoFixo(nivel.movetimeMs),
        opcoes = opcoesDeForca(nivel.forca),
    )

/** `setoption` de força, sempre na mesma ordem e com todas as chaves. */
internal fun opcoesDeForca(forca: ForcaIa): Map<String, String> {
    val (habilidade, eloLimitado) =
        when (forca) {
            is ForcaIa.Habilidade -> forca.nivel to null
            is ForcaIa.EloLimitado -> ForcaIa.HABILIDADE_TOTAL to forca.elo
            ForcaIa.Total -> ForcaIa.HABILIDADE_TOTAL to null
        }
    return buildMap {
        put("MultiPV", "1")
        put("Skill Level", habilidade.toString())
        put("UCI_LimitStrength", (eloLimitado != null).toString())
        // Com o limite desligado o UCI_Elo é ignorado; manda o mínimo para não ficar valor velho
        put("UCI_Elo", (eloLimitado ?: ForcaIa.ELO_MINIMO).toString())
    }
}

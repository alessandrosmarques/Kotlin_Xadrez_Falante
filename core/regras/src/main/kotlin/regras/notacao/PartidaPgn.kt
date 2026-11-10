package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao

/**
 * Uma partida como o PGN a descreve: cabeçalhos, posição de partida e lances.
 *
 * @property cabecalhos pares nome → valor, na ordem do arquivo (`Event`, `White`, `Result`…).
 * @property inicial posição antes do primeiro lance: a inicial do xadrez, ou a do cabeçalho `FEN`.
 * @property lances lances jogados, todos legais em sequência a partir de [inicial].
 */
data class PartidaPgn(
    val cabecalhos: Map<String, String>,
    val inicial: Posicao,
    val lances: List<Lance>,
) {
    /** Resultado do cabeçalho `Result`: `1-0`, `0-1`, `1/2-1/2` ou `*` (em andamento ou desconhecido). */
    val resultado: String
        get() = cabecalhos["Result"] ?: "*"

    /** Todas as posições da partida, da [inicial] à final, uma a mais que a quantidade de lances. */
    fun posicoes(): List<Posicao> = lances.runningFold(inicial) { posicao, lance -> posicao.aplicar(lance) }
}

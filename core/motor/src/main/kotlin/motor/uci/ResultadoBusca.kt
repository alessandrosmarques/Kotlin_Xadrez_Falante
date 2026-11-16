package io.github.alessandrosmarques.xadrezbruxo.motor.uci

/**
 * Resposta do motor a uma [ConsultaUci].
 *
 * @property melhorLance o `bestmove` em UCI, ou `null` se a posição não tem lance (mate ou
 *   afogamento: o Stockfish responde `bestmove (none)`).
 * @property ponder o lance esperado do adversário, se o motor sugeriu.
 * @property linhas a última análise exata de cada linha, em ordem de `multipv` (1 é a melhor);
 *   vazia se o motor respondeu antes de analisar.
 * @property interrompida `true` se o prazo acabou e o cliente mandou `stop`: o resultado é
 *   parcial, o melhor encontrado até ali.
 */
data class ResultadoBusca(
    val melhorLance: String?,
    val ponder: String?,
    val linhas: List<InfoUci>,
    val interrompida: Boolean,
)

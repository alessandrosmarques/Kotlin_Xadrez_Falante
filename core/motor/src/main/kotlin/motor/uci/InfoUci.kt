package io.github.alessandrosmarques.xadrezbruxo.motor.uci

/** Separa os campos de uma linha UCI (um ou mais espaços). */
private val ESPACOS = Regex("\\s+")

/**
 * Uma linha de análise do motor (`info … score … pv …`) com avaliação exata.
 *
 * @property profundidade profundidade da busca em lances de meio (`depth`).
 * @property multipv número da linha quando há `MultiPV` (1 é a melhor).
 * @property avaliacao avaliação do ponto de vista de quem tem a vez.
 * @property variante lances da linha principal em UCI, começando pelo lance avaliado.
 * @property nos nós visitados até aqui, se o motor informou.
 */
data class InfoUci(
    val profundidade: Int,
    val multipv: Int,
    val avaliacao: Avaliacao,
    val variante: List<String>,
    val nos: Long?,
) {
    /** Leitura das linhas `info` do UCI. */
    companion object {
        /**
         * Lê uma linha da saída do motor.
         *
         * @return a análise, ou `null` se a linha não é uma análise completa: outra resposta,
         *   `info string`, `info` sem avaliação ou sem linha principal (`currmove`, `hashfull`)
         *   ou com avaliação de limite (`lowerbound`/`upperbound`), que não é exata; o Stockfish
         *   manda a exata em seguida.
         */
        fun ler(linha: String): InfoUci? {
            val partes = linha.trim().split(ESPACOS)
            if (partes.firstOrNull() != "info") return null
            val campos = CamposInfo()
            var indice = 1
            while (indice < partes.size) {
                if (partes[indice] == "string") return null
                indice = campos.lerCampo(partes, indice)
            }
            return campos.montar()
        }
    }
}

/** Campos lidos de uma linha `info`, ainda incompletos. */
private class CamposInfo {
    private var profundidade: Int? = null
    private var multipv: Int? = null
    private var avaliacao: Avaliacao? = null
    private var deLimite = false
    private var variante: List<String> = emptyList()
    private var nos: Long? = null

    /** Lê o campo que começa em [indice] e devolve o índice do próximo. */
    fun lerCampo(
        partes: List<String>,
        indice: Int,
    ): Int {
        val valor = partes.getOrNull(indice + 1)
        return when (partes[indice]) {
            // A linha principal vai até o fim: todo o resto são lances
            "pv" -> partes.size.also { variante = partes.subList(indice + 1, partes.size) }

            "score" -> lerAvaliacao(partes, indice + 1)

            "depth" -> (indice + 2).also { profundidade = valor?.toIntOrNull() }

            "multipv" -> (indice + 2).also { multipv = valor?.toIntOrNull() }

            "nodes" -> (indice + 2).also { nos = valor?.toLongOrNull() }

            // Campo que não interessa: anda uma palavra; números e lances nunca são nomes de campo
            else -> indice + 1
        }
    }

    /** Lê `cp <n>` ou `mate <n>` e o `lowerbound`/`upperbound` opcional. */
    private fun lerAvaliacao(
        partes: List<String>,
        inicio: Int,
    ): Int {
        val valor = partes.getOrNull(inicio + 1)?.toIntOrNull()
        avaliacao =
            when {
                valor == null -> null
                partes.getOrNull(inicio) == "cp" -> Avaliacao.Centipeoes(valor)
                partes.getOrNull(inicio) == "mate" -> Avaliacao.Mate(valor)
                else -> null
            }
        val seguinte = inicio + 2
        deLimite = partes.getOrNull(seguinte) in setOf("lowerbound", "upperbound")
        return if (deLimite) seguinte + 1 else seguinte
    }

    fun montar(): InfoUci? {
        val profundidadeLida = profundidade ?: return null
        val avaliacaoLida = avaliacao ?: return null
        if (deLimite || variante.isEmpty()) return null
        return InfoUci(profundidadeLida, multipv ?: 1, avaliacaoLida, variante, nos)
    }
}

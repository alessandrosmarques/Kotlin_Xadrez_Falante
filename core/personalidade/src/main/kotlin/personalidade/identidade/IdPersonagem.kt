package io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/** Nome da peça no id (`rei`, `dama`…), sem acento, como no doc 05 §1. */
private val NOME_NO_ID =
    mapOf(
        TipoPeca.REI to "rei",
        TipoPeca.DAMA to "dama",
        TipoPeca.TORRE to "torre",
        TipoPeca.BISPO to "bispo",
        TipoPeca.CAVALO to "cavalo",
        TipoPeca.PEAO to "peao",
    )

/** Última fileira (índice 7): ao jogar de pretas, a fileira de origem é espelhada. */
private const val ULTIMA_FILEIRA = 7

/**
 * Quem é a peça no exército (doc 05 §1): o tipo e a casa de origem do lado das brancas. O
 * personagem é o mesmo com as duas cores; de pretas, ele começa na casa espelhada (`rei-e1` em
 * e8). Um peão promovido continua sendo o mesmo [IdPersonagem] (RF-29).
 *
 * @property casaDeOrigem casa de partida do lado das brancas (fileira 1 ou 2).
 */
data class IdPersonagem(
    val tipo: TipoPeca,
    val casaDeOrigem: Casa,
) {
    init {
        require(casaDeOrigem in ORIGENS.getValue(tipo)) { "$tipo não começa em $casaDeOrigem" }
    }

    /** O id estável nos dados (`rei-e1`, `peao-a2`). */
    val codigo: String
        get() = "${NOME_NO_ID.getValue(tipo)}-${casaDeOrigem.nome}"

    /** A casa onde este personagem começa no exército da [cor]. */
    fun casaInicial(cor: Cor): Casa =
        if (cor == Cor.BRANCA) casaDeOrigem else Casa.de(casaDeOrigem.coluna, ULTIMA_FILEIRA - casaDeOrigem.fileira)

    override fun toString(): String = codigo

    /** Os 16 personagens de um exército e a leitura do id. */
    companion object {
        /** Casas de origem de cada tipo, do lado das brancas (posição inicial da FIDE, art. 2.3). */
        private val ORIGENS: Map<TipoPeca, Set<Casa>> =
            mapOf(
                TipoPeca.REI to casas("e1"),
                TipoPeca.DAMA to casas("d1"),
                TipoPeca.TORRE to casas("a1", "h1"),
                TipoPeca.BISPO to casas("c1", "f1"),
                TipoPeca.CAVALO to casas("b1", "g1"),
                TipoPeca.PEAO to casas("a2", "b2", "c2", "d2", "e2", "f2", "g2", "h2"),
            )

        /** Os 16 personagens de um exército, na ordem do doc 05 §1. */
        val TODOS: List<IdPersonagem> = ORIGENS.flatMap { (tipo, casas) -> casas.map { IdPersonagem(tipo, it) } }

        /** O personagem do [codigo] (`rei-e1`), ou `null` se o código não é de nenhum. */
        fun doCodigo(codigo: String): IdPersonagem? = TODOS.firstOrNull { it.codigo == codigo }

        private fun casas(vararg nomes: String): Set<Casa> =
            nomes.map { requireNotNull(Casa.doNome(it)) { "casa fixa inválida: $it" } }.toCollection(LinkedHashSet())
    }
}

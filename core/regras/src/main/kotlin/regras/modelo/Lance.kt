package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/** O que o lance tem de especial, além de ir de uma casa a outra. */
enum class LanceEspecial {
    /** Lance comum (inclusive captura comum e promoção). */
    NENHUM,

    /** Peão avança duas casas a partir da fileira inicial e cria a casa de en passant (FIDE 3.7.2). */
    AVANCO_DUPLO,

    /** Peão captura en passant (FIDE 3.7.3.1): a peça capturada não está na casa de destino. */
    EN_PASSANT,

    /** Roque do lado do rei (O-O). O lance é registrado como o movimento do rei (FIDE 3.8.2). */
    ROQUE_CURTO,

    /** Roque do lado da dama (O-O-O). */
    ROQUE_LONGO,
}

/**
 * Um lance: origem, destino e o que ele tem de especial. Não sabe se é legal; quem decide é o
 * gerador de lances, que só cria lances legais (passos 11 a 13).
 *
 * @property promocao tipo escolhido quando um peão chega à última fileira, ou `null`.
 * @property captura se o lance tira uma peça adversária (inclusive en passant).
 */
data class Lance(
    val origem: Casa,
    val destino: Casa,
    val promocao: TipoPeca? = null,
    val captura: Boolean = false,
    val especial: LanceEspecial = LanceEspecial.NENHUM,
) {
    init {
        require(origem != destino) { "origem e destino iguais: $origem" }
        require(promocao == null || promocao.promovivel) { "peão não promove a $promocao (FIDE 3.7.5.1)" }
        require(especial != LanceEspecial.EN_PASSANT || captura) { "en passant é sempre captura" }
        require(!ehRoque || !captura) { "roque nunca captura" }
        require(promocao == null || especial == LanceEspecial.NENHUM) {
            "promoção não combina com $especial"
        }
        require(especial != LanceEspecial.AVANCO_DUPLO || !captura) { "avanço duplo não captura" }
    }

    /** Se é roque, curto ou longo. */
    val ehRoque: Boolean
        get() = especial == LanceEspecial.ROQUE_CURTO || especial == LanceEspecial.ROQUE_LONGO

    /**
     * Notação UCI (`e2e4`, `e7e8q`), a que o Stockfish entende (doc 07). Roque sai como o
     * movimento do rei (`e1g1`).
     */
    val uci: String
        get() = "${origem.nome}${destino.nome}${promocao?.simboloFen ?: ""}"

    override fun toString(): String = uci
}

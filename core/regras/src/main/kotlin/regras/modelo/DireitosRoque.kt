package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/** Lado do roque. */
enum class LadoRoque {
    /** Lado do rei (colunas e a h). */
    CURTO,

    /** Lado da dama (colunas a a e). */
    LONGO,
}

/**
 * Direitos de roque que ainda restam (FIDE 3.8.2.1: o rei ou a torre já mexidos perdem o direito
 * para sempre). Ter o direito não quer dizer que o roque seja possível agora: casas ocupadas,
 * atacadas e xeque são conferidos pelo gerador de lances (passo 13).
 */
data class DireitosRoque(
    val brancasCurto: Boolean,
    val brancasLongo: Boolean,
    val pretasCurto: Boolean,
    val pretasLongo: Boolean,
) {
    /** Se [cor] ainda tem o direito de rocar para o [lado]. */
    fun tem(
        cor: Cor,
        lado: LadoRoque,
    ): Boolean =
        when (cor) {
            Cor.BRANCA -> if (lado == LadoRoque.CURTO) brancasCurto else brancasLongo
            Cor.PRETA -> if (lado == LadoRoque.CURTO) pretasCurto else pretasLongo
        }

    /** Os mesmos direitos, sem os de [cor] (o rei mexeu). */
    fun semOsDe(cor: Cor): DireitosRoque =
        when (cor) {
            Cor.BRANCA -> copy(brancasCurto = false, brancasLongo = false)
            Cor.PRETA -> copy(pretasCurto = false, pretasLongo = false)
        }

    /** Os mesmos direitos, sem o de [cor] para o [lado] (a torre daquele lado mexeu ou foi capturada). */
    fun sem(
        cor: Cor,
        lado: LadoRoque,
    ): DireitosRoque =
        when (cor) {
            Cor.BRANCA -> if (lado == LadoRoque.CURTO) copy(brancasCurto = false) else copy(brancasLongo = false)
            Cor.PRETA -> if (lado == LadoRoque.CURTO) copy(pretasCurto = false) else copy(pretasLongo = false)
        }

    /** Campo de roque do FEN: `KQkq`, `Kq`… ou `-` sem nenhum direito. */
    val fen: String
        get() {
            val letras =
                buildString {
                    if (brancasCurto) append('K')
                    if (brancasLongo) append('Q')
                    if (pretasCurto) append('k')
                    if (pretasLongo) append('q')
                }
            return letras.ifEmpty { "-" }
        }

    override fun toString(): String = fen

    /** Conjuntos de direitos prontos. */
    companion object {
        /** Todos os direitos, como na posição inicial. */
        val TODOS = DireitosRoque(brancasCurto = true, brancasLongo = true, pretasCurto = true, pretasLongo = true)

        /** Nenhum direito. */
        val NENHUM = DireitosRoque(brancasCurto = false, brancasLongo = false, pretasCurto = false, pretasLongo = false)
    }
}

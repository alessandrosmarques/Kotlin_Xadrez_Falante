package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

/** Fileira (0 a 7) da casa de en passant quando as brancas jogam: o peão preto passou pela 6ª. */
private const val FILEIRA_EN_PASSANT_BRANCAS_JOGAM = 5

/** Fileira (0 a 7) da casa de en passant quando as pretas jogam: o peão branco passou pela 3ª. */
private const val FILEIRA_EN_PASSANT_PRETAS_JOGAM = 2

/**
 * Posição imutável: o que está em cada casa, quem joga, direitos de roque, casa de en passant e
 * os contadores. É tudo o que o FEN descreve (passo 10).
 *
 * Por dentro, as peças ficam num vetor *mailbox* 0x88 de 128 posições, indexado por
 * [Casa.indice] (ADR-009). O vetor nunca sai da classe, por isso a posição não muda depois de
 * criada; um lance aplicado gera outra posição (passo 11).
 *
 * Não confere se a posição é legal (dois reis, peão na 1ª fileira…): isso é papel do leitor de
 * FEN (passo 10). Aqui só valem as regras que todo campo precisa cumprir.
 *
 * @property vez cor de quem joga agora.
 * @property roques direitos de roque que ainda restam.
 * @property enPassant casa por onde um peão acabou de passar no avanço duplo, ou `null`.
 * @property meiosLances meios-lances desde a última captura ou lance de peão (FIDE 9.3, 9.6.2).
 * @property numeroLance número do lance completo; começa em 1 e sobe depois do lance das pretas.
 */
class Posicao private constructor(
    private val tabuleiro: Array<Peca?>,
    val vez: Cor,
    val roques: DireitosRoque,
    val enPassant: Casa?,
    val meiosLances: Int,
    val numeroLance: Int,
) {
    init {
        require(meiosLances >= 0) { "meios-lances não pode ser negativo: $meiosLances" }
        require(numeroLance >= 1) { "o número do lance começa em 1: $numeroLance" }
        if (enPassant != null) {
            val esperada = if (vez == Cor.BRANCA) FILEIRA_EN_PASSANT_BRANCAS_JOGAM else FILEIRA_EN_PASSANT_PRETAS_JOGAM
            require(enPassant.fileira == esperada) {
                "en passant em $enPassant não combina com a vez das ${vez.name.lowercase()}s"
            }
        }
    }

    /** Peça na [casa], ou `null` se estiver vazia. */
    operator fun get(casa: Casa): Peca? = tabuleiro[casa.indice]

    /** Peças no tabuleiro, de a1 a h8, em ordem estável (doc 15 §9). */
    val pecas: List<Pair<Casa, Peca>>
        get() = Casa.TODAS.mapNotNull { casa -> tabuleiro[casa.indice]?.let { casa to it } }

    /** Casa do rei de [cor], ou `null` se não houver rei dessa cor (só em posição montada para teste). */
    fun casaDoRei(cor: Cor): Casa? = Casa.TODAS.firstOrNull { tabuleiro[it.indice] == Peca(cor, TipoPeca.REI) }

    override fun equals(other: Any?): Boolean =
        other is Posicao &&
            tabuleiro.contentEquals(other.tabuleiro) &&
            vez == other.vez &&
            roques == other.roques &&
            enPassant == other.enPassant &&
            meiosLances == other.meiosLances &&
            numeroLance == other.numeroLance

    override fun hashCode(): Int {
        var hash = tabuleiro.contentHashCode()
        hash = HASH_PRIMO * hash + vez.hashCode()
        hash = HASH_PRIMO * hash + roques.hashCode()
        hash = HASH_PRIMO * hash + enPassant.hashCode()
        hash = HASH_PRIMO * hash + meiosLances
        hash = HASH_PRIMO * hash + numeroLance
        return hash
    }

    /** Desenho do tabuleiro em texto, da 8ª fileira para a 1ª, para mensagens de teste e depuração. */
    override fun toString(): String =
        buildString {
            for (fileira in LADO - 1 downTo 0) {
                for (coluna in 0 until LADO) {
                    append(tabuleiro[Casa.de(coluna, fileira).indice]?.simboloFen ?: '.')
                }
                append('\n')
            }
            append("vez=${vez.name.lowercase()} roques=$roques ep=${enPassant ?: "-"} ")
            append("meiosLances=$meiosLances lance=$numeroLance")
        }

    /** Fábricas de [Posicao]. */
    companion object {
        private const val HASH_PRIMO = 31

        /**
         * Cria uma posição com as [pecas] dadas. O mapa é copiado: mudar o mapa depois não muda
         * a posição.
         */
        fun criar(
            pecas: Map<Casa, Peca>,
            vez: Cor = Cor.BRANCA,
            roques: DireitosRoque = DireitosRoque.NENHUM,
            enPassant: Casa? = null,
            meiosLances: Int = 0,
            numeroLance: Int = 1,
        ): Posicao {
            val tabuleiro = arrayOfNulls<Peca>(TAMANHO_0X88)
            for ((casa, peca) in pecas) tabuleiro[casa.indice] = peca
            return Posicao(tabuleiro, vez, roques, enPassant, meiosLances, numeroLance)
        }

        /** Posição inicial do xadrez (FIDE 2.3). */
        fun inicial(): Posicao {
            val fundo =
                listOf(
                    TipoPeca.TORRE,
                    TipoPeca.CAVALO,
                    TipoPeca.BISPO,
                    TipoPeca.DAMA,
                    TipoPeca.REI,
                    TipoPeca.BISPO,
                    TipoPeca.CAVALO,
                    TipoPeca.TORRE,
                )
            val pecas = linkedMapOf<Casa, Peca>()
            for (coluna in 0 until LADO) {
                pecas[Casa.de(coluna, 0)] = Peca(Cor.BRANCA, fundo[coluna])
                pecas[Casa.de(coluna, 1)] = Peca(Cor.BRANCA, TipoPeca.PEAO)
                pecas[Casa.de(coluna, LADO - 2)] = Peca(Cor.PRETA, TipoPeca.PEAO)
                pecas[Casa.de(coluna, LADO - 1)] = Peca(Cor.PRETA, fundo[coluna])
            }
            return criar(pecas, roques = DireitosRoque.TODOS)
        }
    }
}

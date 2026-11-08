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
 * criada; [aplicar] um lance gera outra posição.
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

    /**
     * Posição depois do [lance]. Não confere se o lance é legal: use só lances do gerador
     * (`GeradorLegal`), que já garantem isso. Trata captura, promoção, en passant e roque, e
     * atualiza direitos de roque, casa de en passant, contadores e vez.
     */
    fun aplicar(lance: Lance): Posicao {
        val peca = checkNotNull(tabuleiro[lance.origem.indice]) { "não há peça em ${lance.origem} para $lance" }
        val novo = tabuleiro.copyOf()
        novo[lance.origem.indice] = null
        if (lance.especial == LanceEspecial.EN_PASSANT) {
            // FIDE 3.7.3.1: o peão capturado está ao lado da origem, não na casa de destino
            novo[Casa.de(lance.destino.coluna, lance.origem.fileira).indice] = null
        }
        novo[lance.destino.indice] = lance.promocao?.let { Peca(peca.cor, it) } ?: peca
        if (lance.ehRoque) moverTorreDoRoque(novo, lance)
        val zeraContador = peca.tipo == TipoPeca.PEAO || lance.captura
        return Posicao(
            tabuleiro = novo,
            vez = vez.oposta,
            roques = roquesDepois(lance, peca),
            enPassant = if (lance.especial == LanceEspecial.AVANCO_DUPLO) casaPulada(lance) else null,
            meiosLances = if (zeraContador) 0 else meiosLances + 1,
            numeroLance = if (vez == Cor.PRETA) numeroLance + 1 else numeroLance,
        )
    }

    // FIDE 3.8.2: no roque a torre vai para a casa que o rei atravessou
    private fun moverTorreDoRoque(
        novo: Array<Peca?>,
        lance: Lance,
    ) {
        val fileira = lance.origem.fileira
        val (deColuna, paraColuna) =
            if (lance.especial ==
                LanceEspecial.ROQUE_CURTO
            ) {
                COLUNA_H to COLUNA_F
            } else {
                COLUNA_A to COLUNA_D
            }
        val origemTorre = Casa.de(deColuna, fileira).indice
        novo[Casa.de(paraColuna, fileira).indice] = novo[origemTorre]
        novo[origemTorre] = null
    }

    // FIDE 3.8.2.1: o rei que mexe perde os dois roques; a torre que sai do canto (ou é
    // capturada nele) leva junto o roque daquele lado
    private fun roquesDepois(
        lance: Lance,
        peca: Peca,
    ): DireitosRoque {
        var direitos = if (peca.tipo == TipoPeca.REI) roques.semOsDe(peca.cor) else roques
        for (canto in listOf(lance.origem, lance.destino)) {
            val (cor, lado) = CANTOS_DAS_TORRES[canto] ?: continue
            direitos = direitos.sem(cor, lado)
        }
        return direitos
    }

    /** Casa entre a origem e o destino do avanço duplo, que vira a casa de en passant. */
    private fun casaPulada(lance: Lance): Casa =
        Casa.de(
            lance.origem.coluna,
            (lance.origem.fileira + lance.destino.fileira) / 2,
        )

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
        private const val COLUNA_A = 0
        private const val COLUNA_D = 3
        private const val COLUNA_F = 5
        private const val COLUNA_H = 7

        /** Casa de origem de cada torre e o roque que ela permite. */
        private val CANTOS_DAS_TORRES: Map<Casa, Pair<Cor, LadoRoque>> =
            mapOf(
                de(COLUNA_A, 0) to (Cor.BRANCA to LadoRoque.LONGO),
                de(COLUNA_H, 0) to (Cor.BRANCA to LadoRoque.CURTO),
                de(COLUNA_A, LADO - 1) to (Cor.PRETA to LadoRoque.LONGO),
                de(COLUNA_H, LADO - 1) to (Cor.PRETA to LadoRoque.CURTO),
            )

        private fun de(
            coluna: Int,
            fileira: Int,
        ) = Casa.de(coluna, fileira)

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

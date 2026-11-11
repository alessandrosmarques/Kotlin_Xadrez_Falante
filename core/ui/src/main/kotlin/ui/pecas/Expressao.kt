package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

/**
 * Figura desenhada. É do `:core:ui`, e não o `TipoPeca` das regras, para que o desenho não dependa
 * do domínio (doc 04): a tela converte um no outro.
 */
enum class FiguraPeca { PEAO, TORRE, BISPO, CAVALO, DAMA, REI }

/** Cor do exército no desenho. */
enum class LadoPeca { BRANCO, PRETO }

/** Sobrancelhas do rosto (docs/visual/pecas.js). */
enum class Sobrancelha { NENHUMA, BRAVO, PREOCUPADO, NEUTRO }

/** Bocas do rosto. */
enum class Boca { SORRISO, RETO, O, DENTES, CARETA, TORTO, TRISTE }

/** Posição dos braços. */
enum class Pose { BAIXO, CINTURA, ACIMA }

/**
 * Expressão de uma peça: o que muda no rosto e no corpo conforme o humor (doc 13). A confiança e o
 * temperamento escolhem a expressão (passos seguintes); aqui só se desenha.
 *
 * @property olharX direção do olhar, de -1 (esquerda) a 1 (direita).
 * @property olharY direção do olhar, de -1 (para cima) a 1 (para baixo).
 * @property palpebra pálpebras caídas, como o bispo sábio.
 * @property suor gota de suor (só o peão a desenha).
 */
data class Expressao(
    val olharX: Float = 0f,
    val olharY: Float = 0f,
    val sobrancelha: Sobrancelha = Sobrancelha.NENHUMA,
    val boca: Boca = Boca.SORRISO,
    val pose: Pose = Pose.BAIXO,
    val palpebra: Boolean = false,
    val suor: Boolean = false,
) {
    init {
        require(olharX in -1f..1f && olharY in -1f..1f) { "olhar vai de -1 a 1: ($olharX, $olharY)" }
    }

    /** Expressões da posição inicial do wireframe aprovado: pretas emburradas, brancas simpáticas. */
    companion object {
        /** Susto da peça capturada enquanto cai (passo 22): olhos para cima, boca em O. */
        val SUSTO = Expressao(olharY = -0.6f, sobrancelha = Sobrancelha.PREOCUPADO, boca = Boca.O)

        /** Expressão de cada peça no wireframe `docs/visual/wireframe-tabuleiro.jpg`. */
        fun doWireframe(
            figura: FiguraPeca,
            lado: LadoPeca,
        ): Expressao = if (lado == LadoPeca.PRETO) pretas(figura) else brancas(figura)

        // As pretas olham para baixo, de cara amarrada
        private fun pretas(figura: FiguraPeca): Expressao =
            when (figura) {
                FiguraPeca.PEAO -> Expressao(olharY = OLHAR_PRETO, sobrancelha = Sobrancelha.BRAVO, boca = Boca.RETO)
                FiguraPeca.TORRE -> Expressao(olharY = OLHAR_PRETO, sobrancelha = Sobrancelha.BRAVO, boca = Boca.RETO)
                FiguraPeca.CAVALO -> Expressao(olharY = OLHAR_PRETO, sobrancelha = Sobrancelha.BRAVO, boca = Boca.TORTO)
                FiguraPeca.BISPO -> Expressao(olharY = OLHAR_PRETO, palpebra = true, boca = Boca.TORTO)
                FiguraPeca.DAMA -> Expressao(olharY = OLHAR_PRETO, sobrancelha = Sobrancelha.BRAVO, boca = Boca.TORTO)
                FiguraPeca.REI -> Expressao(olharY = OLHAR_PRETO, sobrancelha = Sobrancelha.BRAVO, boca = Boca.CARETA)
            }

        private fun brancas(figura: FiguraPeca): Expressao =
            when (figura) {
                FiguraPeca.PEAO -> {
                    Expressao(boca = Boca.SORRISO)
                }

                FiguraPeca.TORRE -> {
                    Expressao(sobrancelha = Sobrancelha.NEUTRO, boca = Boca.SORRISO, pose = Pose.CINTURA)
                }

                FiguraPeca.CAVALO -> {
                    Expressao(boca = Boca.SORRISO)
                }

                FiguraPeca.BISPO -> {
                    Expressao(palpebra = true, boca = Boca.SORRISO)
                }

                FiguraPeca.DAMA -> {
                    Expressao(boca = Boca.SORRISO, pose = Pose.CINTURA)
                }

                // O rei branco é o nervoso do elenco: olha para cima, preocupado, mostrando os dentes
                FiguraPeca.REI -> {
                    Expressao(
                        olharX = OLHAR_REI_X,
                        olharY = OLHAR_REI_Y,
                        sobrancelha = Sobrancelha.PREOCUPADO,
                        boca = Boca.DENTES,
                    )
                }
            }

        private const val OLHAR_PRETO = 0.5f
        private const val OLHAR_REI_X = -0.6f
        private const val OLHAR_REI_Y = -0.4f
    }
}

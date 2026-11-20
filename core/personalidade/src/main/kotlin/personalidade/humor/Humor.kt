package io.github.alessandrosmarques.xadrezbruxo.personalidade.humor

import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento

/**
 * O humor que aparece no rosto da peça (passo 43, doc 05 §1.2): vem da faixa da confiança
 * efetiva, e o medo vem da situação no tabuleiro.
 */
enum class Humor(
    /** Código estável (rótulo no `strings.xml` e testes). */
    val codigo: String,
) {
    CONFIANTE("confiante"),
    NEUTRO("neutro"),
    DESCONFIADO("desconfiado"),
    BRAVO("bravo"),

    /** Atacada e sem defesa: o medo passa na frente de qualquer faixa. */
    COM_MEDO("com_medo"),
    ;

    /** Humores e expressões. */
    companion object {
        /** O humor da peça na [faixa], [ameacada] se está atacada e sem defesa. */
        fun de(
            faixa: FaixaDeComportamento,
            ameacada: Boolean,
        ): Humor =
            if (ameacada) {
                COM_MEDO
            } else {
                when (faixa) {
                    FaixaDeComportamento.LEAL -> CONFIANTE
                    FaixaDeComportamento.NEUTRA -> NEUTRO
                    FaixaDeComportamento.DESCONFIADA -> DESCONFIADO
                    FaixaDeComportamento.REBELDE -> BRAVO
                }
            }

        /**
         * O rosto da peça: a [base] do temperamento modulada pelo [humor] (doc 05 §1.2). O neutro
         * é a própria base; os outros mexem só no que o humor mostra, e o resto do temperamento
         * (pálpebra, olhar, pose) continua, para cada personagem seguir reconhecível.
         */
        fun modular(
            base: ExpressaoBase,
            humor: Humor,
        ): ExpressaoBase =
            when (humor) {
                NEUTRO -> {
                    base
                }

                // Confiante sorri; o sorriso torto do irônico continua torto
                CONFIANTE -> {
                    base.copy(boca = if (base.boca == BOCA_TORTO) BOCA_TORTO else BOCA_SORRISO, suor = false)
                }

                DESCONFIADO -> {
                    base.copy(sobrancelha = SOBRANCELHA_PREOCUPADO, boca = BOCA_RETO)
                }

                BRAVO -> {
                    base.copy(
                        sobrancelha = SOBRANCELHA_BRAVO,
                        boca = BOCA_CARETA,
                        pose = POSE_CINTURA,
                        palpebra = false,
                    )
                }

                COM_MEDO -> {
                    base.copy(
                        sobrancelha = SOBRANCELHA_PREOCUPADO,
                        boca = BOCA_O,
                        pose = POSE_ACIMA,
                        palpebra = false,
                        suor = true,
                    )
                }
            }

        // Os códigos são os do catálogo (ExpressaoBase), os mesmos do desenho no :core:ui
        private const val BOCA_SORRISO = "sorriso"
        private const val BOCA_TORTO = "torto"
        private const val BOCA_RETO = "reto"
        private const val BOCA_CARETA = "careta"
        private const val BOCA_O = "o"
        private const val SOBRANCELHA_PREOCUPADO = "preocupado"
        private const val SOBRANCELHA_BRAVO = "bravo"
        private const val POSE_CINTURA = "cintura"
        private const val POSE_ACIMA = "acima"
    }
}

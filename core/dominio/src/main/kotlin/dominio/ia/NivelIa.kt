package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

/**
 * Um nível da IA (RF-11, doc 07 §4), lido do `balanceamento.json`. O nome mostrado ao jogador
 * vem do `strings.xml` pelo [id] (regra 4 do CLAUDE.md: nenhum texto no código nem nos dados).
 *
 * @property numero posição na escada, de 1 (o mais fraco) em diante.
 * @property id identificador estável, em kebab-case (`aprendiz`, `grao-mago`).
 * @property forca como o motor é enfraquecido.
 * @property movetimeMs tempo de pensar por lance (`go movetime`).
 * @property tempoMaximoMs teto do lance medido no aparelho, com a ida e volta ao processo
 *   (RNF-04: até 0,5 s nos níveis baixos e 2 s no máximo).
 */
data class NivelIa(
    val numero: Int,
    val id: String,
    val forca: ForcaIa,
    val movetimeMs: Long,
    val tempoMaximoMs: Long,
)

/** Fonte da força do motor num nível. */
sealed interface ForcaIa {
    /**
     * O `Skill Level` equivalente, de 0 a 20, para comparar a força dos níveis. Para o `UCI_Elo`,
     * é a conversão do próprio Stockfish 15.1 (`search.cpp`, `Skill`, ajustada em partidas de
     * 60 s + 0,6 s): `((elo - 1346,6) / 143,4)^(1 / 0,806)`.
     */
    fun habilidadeEquivalente(): Double

    /** `Skill Level` de 0 a 19, sem limite de Elo. 0 é o mais fraco que o motor consegue jogar. */
    data class Habilidade(val nivel: Int) : ForcaIa {
        init {
            require(nivel in HABILIDADE_MINIMA..HABILIDADE_MAXIMA_LIMITADA) {
                "Skill Level fora de $HABILIDADE_MINIMA..$HABILIDADE_MAXIMA_LIMITADA: $nivel"
            }
        }

        override fun habilidadeEquivalente(): Double = nivel.toDouble()
    }

    /** `UCI_LimitStrength` com `UCI_Elo`, na escala do Stockfish (não é o Elo de um jogador humano). */
    data class EloLimitado(val elo: Int) : ForcaIa {
        init {
            require(elo in ELO_MINIMO..ELO_MAXIMO) { "UCI_Elo fora de $ELO_MINIMO..$ELO_MAXIMO: $elo" }
        }

        override fun habilidadeEquivalente(): Double =
            Math
                .pow((elo - ELO_DA_HABILIDADE_ZERO) / ELO_POR_HABILIDADE, 1 / EXPOENTE_DA_HABILIDADE)
                .coerceIn(0.0, HABILIDADE_TOTAL.toDouble())
    }

    /** Força total: sem `Skill Level` nem limite de Elo. */
    data object Total : ForcaIa {
        override fun habilidadeEquivalente(): Double = HABILIDADE_TOTAL.toDouble()
    }

    /** Faixas aceitas pelo Stockfish 15.1 (conferidas no emulador, passo 29). */
    companion object {
        /** Menor `Skill Level`. */
        const val HABILIDADE_MINIMA = 0

        /** Maior `Skill Level` que ainda enfraquece; 20 é a força total ([Total]). */
        const val HABILIDADE_MAXIMA_LIMITADA = 19

        /** `Skill Level` da força total. */
        const val HABILIDADE_TOTAL = 20

        /** Menor `UCI_Elo`. */
        const val ELO_MINIMO = 1350

        /** Maior `UCI_Elo`. */
        const val ELO_MAXIMO = 2850

        // Constantes da conversão Elo → Skill Level do Stockfish 15.1 (search.cpp, struct Skill)
        private const val ELO_DA_HABILIDADE_ZERO = 1346.6
        private const val ELO_POR_HABILIDADE = 143.4
        private const val EXPOENTE_DA_HABILIDADE = 0.806
    }
}

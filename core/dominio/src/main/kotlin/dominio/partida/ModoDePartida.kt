package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import kotlin.random.Random

/** Quem joga a partida (RF-01, RF-10). */
sealed interface ModoDePartida {
    /** Dois jogadores no mesmo aparelho (passo 25). */
    data object DoisJogadores : ModoDePartida

    /**
     * Contra o computador (passo 33).
     *
     * @property nivel número do nível da IA no `balanceamento.json` (1 é o Aprendiz).
     * @property corDaIa a cor com que o computador joga; o jogador fica com a outra.
     */
    data class ContraIa(
        val nivel: Int,
        val corDaIa: Cor,
    ) : ModoDePartida {
        init {
            require(nivel > 0) { "nível da IA começa em 1: $nivel" }
        }

        /** A cor do jogador. */
        val corDoJogador: Cor
            get() = corDaIa.oposta

        /** Se é a IA quem joga agora em [estado]. */
        fun ehVezDaIa(estado: EstadoPartida): Boolean = estado.posicao.vez == corDaIa
    }
}

/**
 * A cor que o jogador escolhe contra a IA (RF-10). O código fica gravado na rota e não pode mudar.
 *
 * @property codigo valor estável na rota de navegação.
 */
enum class EscolhaDeCor(val codigo: String) {
    BRANCAS("brancas"),
    PRETAS("pretas"),
    ALEATORIA("aleatoria"),
    ;

    /** A cor do jogador; a aleatória é sorteada com [sorteio] (a semente da partida, doc 15 §9). */
    fun corDoJogador(sorteio: Random): Cor =
        when (this) {
            BRANCAS -> Cor.BRANCA
            PRETAS -> Cor.PRETA
            ALEATORIA -> if (sorteio.nextBoolean()) Cor.BRANCA else Cor.PRETA
        }

    /** Códigos válidos. */
    companion object {
        /** A escolha do [codigo]; desconhecido (rota antiga) vira [BRANCAS]. */
        fun doCodigo(codigo: String?): EscolhaDeCor = entries.firstOrNull { it.codigo == codigo } ?: BRANCAS
    }
}

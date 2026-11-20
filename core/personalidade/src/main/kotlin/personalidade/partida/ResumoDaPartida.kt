package io.github.alessandrosmarques.xadrezbruxo.personalidade.partida

import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/**
 * Como um personagem saiu da partida (passo 44, RF-28). Os valores "depois" são os do fim da
 * partida, antes da regressão da confiança entre partidas (doc 05 §2.1): é o que os eventos da
 * partida fizeram.
 *
 * @property sobreviveu se a peça estava no tabuleiro no fim.
 */
data class ResumoDaPeca(
    val id: IdPersonagem,
    val confiancaAntes: Int,
    val confiancaDepois: Int,
    val xpAntes: Int,
    val xpDepois: Int,
    val nivelAntes: Int,
    val nivelDepois: Int,
    val sobreviveu: Boolean,
) {
    /** A variação da confiança na partida. */
    val variacaoDeConfianca: Int
        get() = confiancaDepois - confiancaAntes

    /** O XP ganho na partida (nunca negativo). */
    val xpGanho: Int
        get() = xpDepois - xpAntes

    /** Se a peça subiu de nível com esta partida. */
    val subiuDeNivel: Boolean
        get() = nivelDepois > nivelAntes
}

/** A situação da fala de encerramento (doc 06): o que o personagem comenta. */
enum class SituacaoDoEncerramento(
    /** O nome da situação no banco de falas (doc 06), estável. */
    val codigo: String,
) {
    SUBIU_NIVEL("subiu_nivel"),
    VITORIA("vitoria"),
    DERROTA("derrota"),
    EMPATE("empate"),
}

/**
 * Quem fala no fim e sobre o quê (passo 44). O texto sai do banco de falas (passos 46–48).
 *
 * @property nivel o nível novo, em [SituacaoDoEncerramento.SUBIU_NIVEL]; senão, o atual.
 */
data class FalaDeEncerramento(
    val quem: IdPersonagem,
    val situacao: SituacaoDoEncerramento,
    val nivel: Int,
)

/**
 * O resumo de um exército no fim da partida (passo 44, RF-28).
 *
 * @property pecas os 16 personagens: primeiro quem subiu de nível, depois quem ganhou mais XP; o
 *   empate fica na ordem do doc 05 §1.
 */
data class ResumoDoExercito(
    val cor: Cor,
    val desfecho: Desfecho,
    val moralAntes: Int,
    val moralDepois: Int,
    val pecas: List<ResumoDaPeca>,
    val fala: FalaDeEncerramento,
) {
    /** Quem subiu de nível, na mesma ordem de [pecas]. */
    val subidas: List<ResumoDaPeca>
        get() = pecas.filter { it.subiuDeNivel }

    /** A variação da moral na partida. */
    val variacaoDaMoral: Int
        get() = moralDepois - moralAntes
}

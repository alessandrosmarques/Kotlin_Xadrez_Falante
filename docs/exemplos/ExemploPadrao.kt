package io.github.alessandrosmarques.xadrezbruxo.exemplos

import kotlin.random.Random

// Arquivo de referência do guia de código (docs/15-padroes-codigo.md).
// Não faz parte do app: mostra, num caso pequeno, como as regras do guia se aplicam.

/** Confiança de uma peça no jogador, de 0 a 100 (doc 05 §2.1). */
@JvmInline
value class Confianca(val valor: Int) {
    init {
        require(valor in MINIMO..MAXIMO) { "Confiança fora da faixa $MINIMO..$MAXIMO: $valor" }
    }

    /** Faixa válida da confiança. */
    companion object {
        /** Menor confiança possível. */
        const val MINIMO = 0

        /** Maior confiança possível. */
        const val MAXIMO = 100
    }
}

/** Resposta de uma peça ao ser tocada. Alternativas fechadas: o `when` é sempre exaustivo. */
sealed interface Obediencia {
    /** A peça aceita o lance sem comentar. */
    data object Obedece : Obediencia

    /** A peça aceita, mas reclama (RF-23). */
    data object Reclama : Obediencia

    /** A peça recusa; o jogador continua na vez e escolhe outra (ADR-004). */
    data object Recusa : Obediencia
}

/**
 * Limites de confiança que separam obedecer, reclamar e recusar.
 *
 * Os valores vêm de `balanceamento.json`, nunca do código (doc 15 §1.5).
 */
data class LimitesObediencia(
    val reclamaAbaixoDe: Int,
    val podeRecusarAbaixoDe: Int,
    val chanceRecusa: Double,
)

/**
 * Decide se a peça aceita ser movida neste lance.
 *
 * Determinística: a mesma [semente] dá sempre a mesma resposta, então tocar na mesma
 * peça de novo não muda o resultado (RF-25).
 *
 * @param confiancaEfetiva confiança já misturada com a moral do exército (doc 05 §2.2).
 * @param obrigada `true` quando só esta peça pode jogar; nesse caso ela nunca recusa.
 * @param semente derivada da semente da partida, do ply e da peça.
 */
fun decidirObediencia(
    confiancaEfetiva: Confianca,
    obrigada: Boolean,
    limites: LimitesObediencia,
    semente: Long,
): Obediencia {
    // ADR-004: recusar uma peça obrigada travaria a partida, pois não existe "passe" no xadrez
    if (obrigada) return Obediencia.Obedece

    val sorteio = Random(semente).nextDouble()
    return when {
        confiancaEfetiva.valor < limites.podeRecusarAbaixoDe && sorteio < limites.chanceRecusa -> Obediencia.Recusa
        confiancaEfetiva.valor < limites.reclamaAbaixoDe -> Obediencia.Reclama
        else -> Obediencia.Obedece
    }
}

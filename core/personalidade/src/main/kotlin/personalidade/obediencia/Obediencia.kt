package io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.RegrasDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import kotlin.math.pow
import kotlin.random.Random

/** O que a peça faz quando o jogador a toca (doc 05 §2.4–2.5). */
enum class Obediencia {
    /** Vai sem comentar. */
    OBEDECE,

    /** Vai, mas reclama (fala de reclamação). */
    RECLAMA,

    /** Não vai neste lance: o jogador continua na vez e escolhe outra peça (ADR-004). */
    RECUSA,
}

/** Por que a peça não pode recusar, mesmo rebelde (doc 05 §2.5, ADR-004). */
enum class Obrigacao {
    /** A peça tem o único lance legal da posição. */
    UNICO_LANCE,

    /** O rei está em xeque e todo lance que sai do xeque é desta peça. */
    UNICA_SAIDA_DO_XEQUE,

    /** É a única peça com lances legais. */
    UNICA_PECA,
}

/**
 * O lance em que a peça foi tocada.
 *
 * @property semente semente da partida (a mesma do [ply] 0 até o fim, RNF-12).
 * @property ply meio-lance atual, contado do início da partida.
 * @property lancesDesdeAUltimaRecusa lances do jogador desde a última recusa: 0 se ela foi neste
 *   mesmo lance, `null` se ainda não houve recusa na partida.
 * @property recusasLigadas falso com a opção "Recusas desligadas" (Q3): a peça só reclama.
 */
data class ContextoDoToque(
    val semente: Long,
    val ply: Int,
    val lancesDesdeAUltimaRecusa: Int?,
    val recusasLigadas: Boolean = true,
) {
    init {
        require(ply >= 0) { "ply negativo: $ply" }
        require(lancesDesdeAUltimaRecusa == null || lancesDesdeAUltimaRecusa >= 0) {
            "lances desde a última recusa negativo: $lancesDesdeAUltimaRecusa"
        }
    }
}

/**
 * Decide se a peça tocada obedece, reclama ou recusa (passo 39, doc 05 §2.4–2.5, ADR-003 e
 * ADR-004). A decisão nunca muda o que é legal: a recusa só obriga a escolher outra peça, e
 * nunca acontece quando a peça é obrigada ([obrigacao]).
 *
 * O sorteio é `Random(semente xor hash(id) xor ply)` (RF-25): tocar de novo a mesma peça no mesmo
 * lance, ou desfazer e refazer, dá o mesmo resultado.
 */
class DecisorDeObediencia(private val regras: RegrasDeConfianca) {
    private val modelo = ModeloDeConfianca(regras)

    /**
     * Se a peça na [origem] é obrigada a obedecer na [posicao] (vez de quem a toca), e por quê; ou
     * `null` se ela pode recusar. Sem lance legal, a peça nem pode ser escolhida: também `null`.
     */
    fun obrigacao(
        posicao: Posicao,
        origem: Casa,
    ): Obrigacao? {
        val legais = GeradorLegal.lances(posicao)
        val origens = legais.map { it.origem }.toSet()
        return when {
            origem !in origens -> null

            legais.size == 1 -> Obrigacao.UNICO_LANCE

            origens.size > 1 -> null

            // Em xeque, todo lance legal sai do xeque: se só esta peça tem lances, só ela salva o rei
            Ataques.emXeque(posicao) -> Obrigacao.UNICA_SAIDA_DO_XEQUE

            else -> Obrigacao.UNICA_PECA
        }
    }

    /**
     * A decisão para a peça [id], com confiança efetiva [ce] (passo 38), tocada no [contexto].
     *
     * @param obrigacao o resultado de [obrigacao] para a peça tocada.
     */
    fun decidir(
        id: IdPersonagem,
        ce: Double,
        contexto: ContextoDoToque,
        obrigacao: Obrigacao?,
    ): Obediencia {
        val sorteio = Random(contexto.semente xor id.codigo.hashCode().toLong() xor contexto.ply.toLong())
        return when (modelo.faixa(ce)) {
            FaixaDeComportamento.LEAL, FaixaDeComportamento.NEUTRA -> {
                Obediencia.OBEDECE
            }

            FaixaDeComportamento.DESCONFIADA -> {
                if (sorteio.nextDouble() < regras.chanceDeReclamar) Obediencia.RECLAMA else Obediencia.OBEDECE
            }

            // A rebelde, quando obedece, sempre reclama
            FaixaDeComportamento.REBELDE -> {
                if (podeRecusar(contexto, obrigacao) && sorteio.nextDouble() < chanceDeRecusa(ce)) {
                    Obediencia.RECUSA
                } else {
                    Obediencia.RECLAMA
                }
            }
        }
    }

    /**
     * Quantas insistências a peça [id], que recusou no [contexto], aguenta antes de ceder (doc 05
     * §2.5): sorteado de `insistencias.minima` a `insistencias.maxima`, sempre o mesmo para a peça
     * no lance (desfazer e refazer não muda).
     */
    fun insistenciasParaCeder(
        id: IdPersonagem,
        contexto: ContextoDoToque,
    ): Int {
        val sorteio = Random(contexto.semente xor id.codigo.hashCode().toLong() xor contexto.ply.toLong())
        // O primeiro número da sequência é o da recusa; o seguinte, o das insistências
        sorteio.nextDouble()
        return sorteio.nextInt(regras.recusa.insistenciasMinimas, regras.recusa.insistenciasMaximas + 1)
    }

    /**
     * Chance de recusa da peça rebelde (doc 05 §2.5): `p = fator × ((limiar − ce) / limiar)^expoente + base`,
     * com o limiar no início da faixa desconfiada. Zero fora da faixa rebelde.
     */
    fun chanceDeRecusa(ce: Double): Double {
        val limiar = regras.faixas.desconfiada.toDouble()
        if (ce >= limiar) return 0.0
        val distancia = (limiar - ce.coerceAtLeast(0.0)) / limiar
        return regras.recusa.fator * distancia.pow(regras.recusa.expoente) + regras.recusa.base
    }

    // Limite de frustração (R1): no máximo 1 recusa a cada N lances do jogador, nunca 2 no mesmo lance
    private fun podeRecusar(
        contexto: ContextoDoToque,
        obrigacao: Obrigacao?,
    ): Boolean {
        val desde = contexto.lancesDesdeAUltimaRecusa
        val foraDoLimite = desde == null || desde >= regras.recusa.lancesEntreRecusas
        return contexto.recusasLigadas && obrigacao == null && foraDoLimite
    }
}

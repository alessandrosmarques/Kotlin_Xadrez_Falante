package io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.RegrasDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlin.math.abs
import kotlin.math.roundToInt

/** Uma peça do exército que está no tabuleiro: o tipo atual (o peão promovido muda) e a casa. */
data class PecaEmJogo(
    val tipo: TipoPeca,
    val casa: Casa,
)

/** A faixa de comportamento pela confiança efetiva (doc 05 §2.4). */
enum class FaixaDeComportamento {
    /** Fala com entusiasmo; dá dicas espontâneas mais vezes. */
    LEAL,

    /** Comportamento padrão. */
    NEUTRA,

    /** Reclama ao ser movida, mas obedece. */
    DESCONFIADA,

    /** Pode recusar (passo 39); quando obedece, sempre reclama. */
    REBELDE,
}

/**
 * A confiança de cada personagem de um exército (doc 05 §2.1), na escala das [RegrasDeConfianca].
 * Imutável: cada evento devolve um exército novo.
 */
data class ConfiancaDoExercito(val valores: Map<IdPersonagem, Int>) {
    init {
        require(valores.keys == IdPersonagem.TODOS.toSet()) { "o exército tem os 16 personagens" }
    }

    /** A confiança de [id]. */
    fun de(id: IdPersonagem): Int = valores.getValue(id)
}

/**
 * O modelo de confiança do doc 05 §2, com os números das [regras] (`balanceamento.json`). Puro e
 * determinístico: os mesmos eventos dão sempre a mesma confiança, então desfazer é refazer pelo
 * histórico (RNF-12). Não tem sorteio; a recusa, que sorteia, é o passo 39.
 *
 * "Todas as peças", nos eventos durante a partida, são as do exército que estão no tabuleiro
 * ([vivas]); no fim da partida, são os 16, porque todos jogaram.
 */
class ModeloDeConfianca(private val regras: RegrasDeConfianca) {
    /** Um exército novo, com todos na confiança inicial (doc 05 §2.1). */
    fun exercitoNovo(): ConfiancaDoExercito = ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { regras.inicial })

    /**
     * Quanto cada personagem muda com o [evento] (só os que mudam). Os registros da partida guardam
     * os eventos, e o resumo e a auditoria são refeitos a partir deles (doc 08).
     *
     * @param vivas as peças deste exército no tabuleiro, com o tipo atual e a casa.
     */
    fun variacoes(
        evento: EventoDeConfianca,
        vivas: Map<IdPersonagem, PecaEmJogo>,
    ): Map<IdPersonagem, Int> =
        when (evento) {
            is EventoDeConfianca.LanceAvaliado -> {
                val faixa = regras.faixaDoCpl(evento.cpl)
                // A capivarada abala o exército inteiro: as outras vivas sentem o "demais" da faixa
                vivas.keys.associateWith { faixa.demais } + (evento.peca to faixa.pecaMovida)
            }

            is EventoDeConfianca.CedeuAInsistencia -> {
                mapOf(evento.peca to regras.recusa.aoCeder)
            }

            is EventoDeConfianca.DicaSeguida -> {
                mapOf(evento.quemDeu to regras.dica.seguida)
            }

            is EventoDeConfianca.DicaIgnorada -> {
                mapOf(evento.quemDeu to variacaoDaDicaIgnorada(evento.diferenca))
            }

            is EventoDeConfianca.SacrificioAToa -> {
                variacoesDoSacrificioAToa(evento.casaDaCaptura, vivas)
            }

            EventoDeConfianca.SacrificioComProposito -> {
                vivas.keys.associateWith { regras.sacrificioComProposito }
            }

            is EventoDeConfianca.FimDaPartida -> {
                IdPersonagem.TODOS.associateWith { variacaoDoFim(evento.desfecho) }
            }
        }.filterValues { it != 0 }

    /** O exército depois do [evento], com cada confiança presa à escala (doc 05 §2.1). */
    fun aplicar(
        exercito: ConfiancaDoExercito,
        evento: EventoDeConfianca,
        vivas: Map<IdPersonagem, PecaEmJogo>,
    ): ConfiancaDoExercito {
        val mudancas = variacoes(evento, vivas)
        return ConfiancaDoExercito(
            exercito.valores.mapValues { (id, c) -> (c + (mudancas[id] ?: 0)).coerceIn(regras.minima, regras.maxima) },
        )
    }

    /**
     * A moral (doc 05 §2.2): média das confianças das peças vivas, ponderada pela liderança do tipo
     * atual de cada uma (o peão promovido a dama pesa como dama).
     */
    fun moral(
        exercito: ConfiancaDoExercito,
        vivas: Map<IdPersonagem, PecaEmJogo>,
    ): Double {
        // Sem peça viva não há partida (o rei nunca sai); a moral fica na confiança inicial
        if (vivas.isEmpty()) return regras.inicial.toDouble()
        val pesos = vivas.mapValues { (_, peca) -> regras.pesoDeLideranca.getValue(peca.tipo) }
        return pesos.entries.sumOf { (id, peso) -> peso * exercito.de(id) }.toDouble() / pesos.values.sum()
    }

    /**
     * A confiança efetiva de [id] (doc 05 §2.2): a dele, puxada pela moral do exército
     * (`ce = (1 − p) × c + p × M`). É o valor que decide reclamação e recusa.
     */
    fun efetiva(
        exercito: ConfiancaDoExercito,
        id: IdPersonagem,
        vivas: Map<IdPersonagem, PecaEmJogo>,
    ): Double = (1 - regras.pesoDaMoral) * exercito.de(id) + regras.pesoDaMoral * moral(exercito, vivas)

    /** A faixa de comportamento da confiança efetiva [ce] (doc 05 §2.4). */
    fun faixa(ce: Double): FaixaDeComportamento =
        when {
            ce >= regras.faixas.leal -> FaixaDeComportamento.LEAL
            ce >= regras.faixas.neutra -> FaixaDeComportamento.NEUTRA
            ce >= regras.faixas.desconfiada -> FaixaDeComportamento.DESCONFIADA
            else -> FaixaDeComportamento.REBELDE
        }

    /**
     * O exército no começo da partida seguinte (doc 05 §2.1): cada confiança anda uma fração do
     * caminho até a inicial (`c = c + r × (inicial − c)`), para o jogador sempre poder se recuperar.
     */
    fun entrePartidas(exercito: ConfiancaDoExercito): ConfiancaDoExercito =
        ConfiancaDoExercito(
            exercito.valores.mapValues { (_, c) ->
                (c + regras.regressaoEntrePartidas * (regras.inicial - c)).roundToInt()
            },
        )

    /**
     * O que foi a captura de uma peça (doc 05 §2.3), olhando a avaliação `lances_depois` lances
     * depois (`balanceamento.json`), do ponto de vista de quem perdeu a peça.
     *
     * @param queda quanto a avaliação caiu, em centipeões (negativo se subiu).
     * @param recuperouMaterial se o material perdido voltou nesse meio-tempo (aí não foi à toa).
     * @return [Sacrificio.A_TOA], [Sacrificio.COM_PROPOSITO], ou `null` no meio do caminho.
     */
    fun classificarSacrificio(
        queda: Int,
        recuperouMaterial: Boolean,
    ): Sacrificio? =
        when {
            queda >= regras.sacrificioAToa.quedaMinima && !recuperouMaterial -> Sacrificio.A_TOA
            queda <= 0 -> Sacrificio.COM_PROPOSITO
            else -> null
        }

    private fun variacaoDaDicaIgnorada(diferenca: Int): Int =
        when {
            diferenca >= regras.dica.perdaParaIgnorada -> regras.dica.ignorada
            diferenca < regras.dica.diferencaDeRespeito -> regras.dica.respeito
            else -> 0
        }

    // A capturada já saiu do tabuleiro: só as vivas sentem, pela distância até a casa da captura
    private fun variacoesDoSacrificioAToa(
        casaDaCaptura: Casa,
        vivas: Map<IdPersonagem, PecaEmJogo>,
    ): Map<IdPersonagem, Int> =
        vivas.mapValues { (_, peca) ->
            val perto = distancia(peca.casa, casaDaCaptura) <= regras.sacrificioAToa.raio
            if (perto) regras.sacrificioAToa.vizinhas else regras.sacrificioAToa.demais
        }

    private fun variacaoDoFim(desfecho: Desfecho): Int =
        when (desfecho) {
            Desfecho.VITORIA -> regras.fimDaPartida.vitoria
            Desfecho.EMPATE -> regras.fimDaPartida.empate
            Desfecho.DERROTA -> regras.fimDaPartida.derrota
            Desfecho.ABANDONO -> regras.fimDaPartida.abandono
        }

    /** Distância em casas, como o rei anda (a maior das diferenças de coluna e fileira). */
    private fun distancia(
        a: Casa,
        b: Casa,
    ): Int = maxOf(abs(a.coluna - b.coluna), abs(a.fileira - b.fileira))
}

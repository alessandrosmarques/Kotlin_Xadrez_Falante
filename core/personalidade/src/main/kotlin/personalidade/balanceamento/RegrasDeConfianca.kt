package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/**
 * Os números da confiança (doc 05 §2). Toda variação é em pontos da escala [minima]..[maxima].
 *
 * @property inicial confiança de um personagem novo, e o alvo da regressão entre partidas.
 * @property regressaoEntrePartidas fração do caminho até [inicial] que a confiança anda a cada
 *   partida nova (`c = c + r × (inicial − c)`), para o jogador sempre poder se recuperar.
 * @property pesoDeLideranca peso de cada tipo de peça na moral (média ponderada das vivas).
 * @property pesoDaMoral quanto a moral entra na confiança efetiva (`ce = (1 − p) × c + p × M`).
 * @property chanceDeReclamar probabilidade de a peça desconfiada reclamar ao ser movida.
 * @property porCpl a variação pela qualidade do lance, da faixa de menor CPL para a de maior.
 * @property sacrificioComProposito variação de todas quando uma peça é capturada sem a avaliação cair.
 * @property dicaEspontanea chance de a peça oferecer uma dica ao ser tocada (RF-30), por faixa.
 */
data class RegrasDeConfianca(
    val inicial: Int,
    val minima: Int,
    val maxima: Int,
    val regressaoEntrePartidas: Double,
    val pesoDeLideranca: Map<TipoPeca, Int>,
    val pesoDaMoral: Double,
    val faixas: FaixasDeConfianca,
    val chanceDeReclamar: Double,
    val recusa: RegrasDeRecusa,
    val porCpl: List<FaixaDeCpl>,
    val dica: VariacoesDaDica,
    val sacrificioAToa: SacrificioAToa,
    val sacrificioComProposito: Int,
    val fimDaPartida: VariacoesDoFim,
    val dicaEspontanea: DicaEspontanea,
) {
    init {
        exigir(minima in 0 until maxima, "confianca") { "use 0 ≤ minima < maxima (minima $minima, maxima $maxima)" }
        exigir(inicial in minima..maxima, "confianca.inicial") { "fora de $minima..$maxima: $inicial" }
        exigir(regressaoEntrePartidas in FRACAO, "confianca.regressao_entre_partidas") {
            "fora de 0..1: $regressaoEntrePartidas"
        }
        exigir(pesoDeLideranca.keys == TipoPeca.entries.toSet(), "confianca.peso_lideranca") {
            "precisa de um peso para cada peça (${TipoPeca.entries.joinToString { it.name.lowercase() }})"
        }
        exigir(
            pesoDeLideranca.values.all {
                it > 0
            },
            "confianca.peso_lideranca",
        ) { "pesos precisam ser positivos: $pesoDeLideranca" }
        exigir(pesoDaMoral in FRACAO, "confianca.peso_da_moral") { "fora de 0..1: $pesoDaMoral" }
        exigir(faixas.desconfiada > minima && faixas.leal <= maxima, "confianca.faixas") {
            "as faixas precisam caber entre $minima e $maxima"
        }
        exigir(
            chanceDeReclamar in FRACAO,
            "confianca.chance_de_reclamar_desconfiada",
        ) { "fora de 0..1: $chanceDeReclamar" }
        validarCpl()
        val amplitude = maxima - minima
        val variacoes =
            porCpl.flatMap { listOf(it.pecaMovida, it.demais) } + dica.todas() + sacrificioAToa.todas() +
                fimDaPartida.todas() + sacrificioComProposito + recusa.aoCeder
        exigir(variacoes.all { it in -amplitude..amplitude }, "confianca") {
            "variação maior que a escala inteira ($amplitude pontos): ${variacoes.filter {
                it !in -amplitude..amplitude
            }}"
        }
    }

    private fun validarCpl() {
        exigir(porCpl.size >= 2, "confianca.por_cpl") { "precisa de pelo menos duas faixas" }
        exigir(porCpl.dropLast(1).all { it.ate != null } && porCpl.last().ate == null, "confianca.por_cpl") {
            "toda faixa tem \"ate\", menos a última, que vale para o resto"
        }
        val limites = porCpl.mapNotNull { it.ate }
        exigir(limites.first() >= 0 && limites.zipWithNext().all { (a, b) -> a < b }, "confianca.por_cpl") {
            "os \"ate\" precisam crescer a partir de 0: $limites"
        }
    }

    /** A faixa de um lance com perda de [cpl] centipeões: a primeira com `ate` ≥ CPL, ou a última. */
    fun faixaDoCpl(cpl: Int): FaixaDeCpl = porCpl.first { it.ate == null || cpl <= it.ate }
}

/**
 * Limites das faixas de comportamento pela confiança efetiva (doc 05 §2.4): a partir de [leal] a
 * peça é leal; de [neutra] até antes dela, neutra; de [desconfiada] até antes, desconfiada (reclama);
 * abaixo de [desconfiada], rebelde (pode recusar).
 */
data class FaixasDeConfianca(
    val leal: Int,
    val neutra: Int,
    val desconfiada: Int,
) {
    init {
        exigir(desconfiada < neutra && neutra < leal, "confianca.faixas") {
            "use desconfiada < neutra < leal ($desconfiada, $neutra, $leal)"
        }
    }
}

/**
 * A recusa da peça rebelde (doc 05 §2.5): `p = fator × ((limiar − ce) / limiar)^expoente + base`,
 * com o limiar no início da faixa desconfiada.
 *
 * @property lancesEntreRecusas no máximo uma recusa a cada tantos lances do jogador.
 * @property insistenciasMinimas o jogador que toca de novo a peça que recusou insiste; ela cede
 *   depois de um número sorteado de insistências, de [insistenciasMinimas] a [insistenciasMaximas].
 * @property aoCeder variação da confiança da peça que cedeu e jogou o lance.
 */
data class RegrasDeRecusa(
    val base: Double,
    val fator: Double,
    val expoente: Double,
    val lancesEntreRecusas: Int,
    val insistenciasMinimas: Int,
    val insistenciasMaximas: Int,
    val aoCeder: Int,
) {
    init {
        exigir(base in FRACAO, "confianca.recusa.base") { "fora de 0..1: $base" }
        exigir(fator >= 0 && base + fator <= 1.0, "confianca.recusa.fator") {
            "a chance máxima (base + fator = ${base + fator}) passa de 1"
        }
        exigir(expoente > 0, "confianca.recusa.expoente") { "precisa ser positivo: $expoente" }
        exigir(lancesEntreRecusas >= 1, "confianca.recusa.lances_entre_recusas") {
            "precisa ser ao menos 1: $lancesEntreRecusas"
        }
        exigir(insistenciasMinimas in 1..insistenciasMaximas, "confianca.recusa.insistencias") {
            "use 1 ≤ minima ≤ maxima (minima $insistenciasMinimas, maxima $insistenciasMaximas)"
        }
        exigir(aoCeder <= 0, "confianca.recusa.ao_ceder") { "ceder não aumenta a confiança: $aoCeder" }
    }
}

/**
 * Variação de confiança por qualidade do lance (doc 05 §2.3).
 *
 * @property ate maior CPL da faixa, ou `null` na última faixa (todo o resto).
 * @property pecaMovida variação da peça que jogou.
 * @property demais variação das outras peças (a capivarada abala o exército inteiro).
 */
data class FaixaDeCpl(
    val ate: Int?,
    val pecaMovida: Int,
    val demais: Int = 0,
)

/**
 * Variações ligadas à dica (doc 05 §2.3).
 *
 * @property seguida a peça que deu a dica, quando o jogador a seguiu.
 * @property perdaParaIgnorada a partir desta diferença (cp) para a dica, ignorar a dica custa [ignorada].
 * @property diferencaDeRespeito abaixo desta diferença (cp), ignorar a dica rende [respeito].
 */
data class VariacoesDaDica(
    val seguida: Int,
    val perdaParaIgnorada: Int,
    val ignorada: Int,
    val diferencaDeRespeito: Int,
    val respeito: Int,
) {
    init {
        exigir(diferencaDeRespeito in 0 until perdaParaIgnorada, "confianca.dica") {
            "use 0 ≤ respeito_diferenca_maxima_cp < ignorada_perda_minima_cp ($diferencaDeRespeito, $perdaParaIgnorada)"
        }
    }

    internal fun todas() = listOf(seguida, ignorada, respeito)
}

/**
 * Sacrifício à toa (doc 05 §2.3): a peça foi capturada e, [lancesDepois] lances depois, a avaliação
 * caiu pelo menos [quedaMinima] cp sem recuperar material.
 *
 * @property raio distância (em casas) das peças vizinhas da capturada, que sentem mais.
 */
data class SacrificioAToa(
    val quedaMinima: Int,
    val lancesDepois: Int,
    val raio: Int,
    val vizinhas: Int,
    val demais: Int,
) {
    init {
        exigir(quedaMinima > 0, "confianca.sacrificio_a_toa.queda_minima_cp") { "precisa ser positiva: $quedaMinima" }
        exigir(
            lancesDepois >= 1,
            "confianca.sacrificio_a_toa.lances_depois",
        ) { "precisa ser ao menos 1: $lancesDepois" }
        exigir(
            raio in 1..CASAS_POR_LADO,
            "confianca.sacrificio_a_toa.raio_casas",
        ) { "fora de 1..$CASAS_POR_LADO: $raio" }
    }

    internal fun todas() = listOf(vizinhas, demais)

    private companion object {
        const val CASAS_POR_LADO = 8
    }
}

/**
 * Chance de a peça tocada oferecer uma dica sem o jogador pedir (RF-30, decidido em 19/11/2026):
 * a leal oferece mais; a desconfiada e a rebelde nunca oferecem.
 */
data class DicaEspontanea(
    val leal: Double,
    val neutra: Double,
) {
    init {
        exigir(leal in FRACAO && neutra in FRACAO, "confianca.dica_espontanea") { "fora de 0..1: $leal, $neutra" }
        exigir(neutra <= leal, "confianca.dica_espontanea") { "a neutra não oferece mais que a leal ($neutra > $leal)" }
    }
}

/** Variação de todas as peças no fim da partida (doc 05 §2.3). */
data class VariacoesDoFim(
    val vitoria: Int,
    val empate: Int,
    val derrota: Int,
    val abandono: Int,
) {
    internal fun todas() = listOf(vitoria, empate, derrota, abandono)
}

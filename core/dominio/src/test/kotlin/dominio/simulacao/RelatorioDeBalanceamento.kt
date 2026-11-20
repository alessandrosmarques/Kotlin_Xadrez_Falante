package io.github.alessandrosmarques.xadrezbruxo.dominio.simulacao

import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import java.util.Locale

/** Níveis de sabedoria acima do primeiro, para o tempo até cada um. */
private val NIVEIS = 2..5

/** Faixas de partidas da carreira, para ver a recusa mudar com o tempo. */
private val TRECHOS = listOf(1..10, 11..30, 31..60, 61..100, 101..Int.MAX_VALUE)

/** Lances do jogador numa partida típica, para comparar perfis com partidas de durações diferentes. */
private const val LANCES_DE_UMA_PARTIDA = 40

/** Um perfil de jogador simulado e as carreiras que ele jogou. */
data class PerfilSimulado(
    val nome: String,
    val temperatura: Double,
    val carreiras: List<List<PartidaSimulada>>,
)

/**
 * O relatório da simulação de balanceamento (passo 45) em Markdown: recusas e reclamações por
 * partida (no geral e por trecho da carreira), moral, XP por partida e por tipo de peça e quantas
 * partidas cada tipo leva até cada nível.
 */
object RelatorioDeBalanceamento {
    /** O relatório dos [perfis] contra um adversário de [temperaturaDoAdversario]. */
    fun markdown(
        perfis: List<PerfilSimulado>,
        temperaturaDoAdversario: Double,
    ): String =
        buildString {
            appendLine("# Simulação de balanceamento")
            appendLine()
            appendLine("Adversário sem personalidade, temperatura ${fmt(temperaturaDoAdversario)}.")
            appendLine()
            appendLine(geral(perfis))
            perfis.forEach { appendLine(doPerfil(it)) }
        }

    private fun geral(perfis: List<PerfilSimulado>): String =
        buildString {
            appendLine(
                "| Perfil | Temp. | Partidas | Lances/partida | CPL médio | V/E/D % | Recusas/partida | " +
                    "Recusas/40 lances | 0 recusas | 1–3 | > 3 | Reclamações/40 lances | Moral no início |",
            )
            appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|")
            perfis.forEach { perfil ->
                val todas = perfil.carreiras.flatten()
                val recusas = todas.map { it.recusas }
                appendLine(
                    "| ${perfil.nome} | ${fmt(
                        perfil.temperatura,
                    )} | ${todas.size} | ${fmt(todas.map { it.lancesDoJogador }.average())} | " +
                        "${fmt(
                            todas.map { it.cplMedio }.average(),
                        )} | ${vitoriasEmpatesDerrotas(todas)} | ${fmt(recusas.average())} | " +
                        "${fmt(porQuarenta(todas) { it.recusas })} | ${pct(recusas.count { it == 0 }, todas.size)} | " +
                        "${pct(
                            recusas.count { it in 1..3 },
                            todas.size,
                        )} | ${pct(recusas.count { it > 3 }, todas.size)} | " +
                        "${fmt(
                            porQuarenta(todas) { it.reclamacoes },
                        )} | ${fmt(todas.map { it.moralNoInicio }.average())} |",
                )
            }
        }

    private fun doPerfil(perfil: PerfilSimulado): String =
        buildString {
            appendLine("## ${perfil.nome}")
            appendLine()
            appendLine(
                "| Partidas da carreira | Recusas/partida | Reclamações/partida | Moral no início | XP/peça/partida |",
            )
            appendLine("|---|---|---|---|---|")
            TRECHOS.forEach { trecho ->
                val doTrecho = perfil.carreiras.flatMap { c -> c.filterIndexed { i, _ -> i + 1 in trecho } }
                if (doTrecho.isNotEmpty()) {
                    val nome =
                        if (trecho.last ==
                            Int.MAX_VALUE
                        ) {
                            "${trecho.first}+"
                        } else {
                            "${trecho.first}–${trecho.last}"
                        }
                    appendLine(
                        "| $nome | ${fmt(doTrecho.map { it.recusas }.average())} | " +
                            "${fmt(
                                doTrecho.map { it.reclamacoes }.average(),
                            )} | ${fmt(doTrecho.map { it.moralNoInicio }.average())} | " +
                            "${fmt(doTrecho.flatMap { p -> p.resumo.pecas.map { it.xpGanho } }.average())} |",
                    )
                }
            }
            appendLine()
            appendLine("| Tipo | XP/partida | " + NIVEIS.joinToString(" | ") { "Nível $it (partida)" } + " |")
            appendLine("|---|---|" + NIVEIS.joinToString("") { "---|" })
            TipoPeca.entries.forEach { tipo -> appendLine(linhaDoTipo(perfil, tipo)) }
            appendLine()
            appendLine(
                "Partida em que o personagem chega ao nível: mediana entre os personagens do tipo e as " +
                    "carreiras; \"—\" se a maioria não chegou.",
            )
        }

    private fun linhaDoTipo(
        perfil: PerfilSimulado,
        tipo: TipoPeca,
    ): String {
        val ids = IdPersonagem.TODOS.filter { it.tipo == tipo }
        val xp =
            perfil.carreiras.flatten().flatMap { p ->
                p.resumo.pecas
                    .filter { it.id in ids }
                    .map { it.xpGanho }
            }
        val ate =
            NIVEIS.map { nivel ->
                val chegadas =
                    perfil.carreiras.flatMap { carreira ->
                        ids.map { id ->
                            carreira
                                .indexOfFirst { p ->
                                    p.resumo.pecas
                                        .single { it.id == id }
                                        .nivelDepois >= nivel
                                }.takeIf { it >= 0 }
                                ?.plus(1)
                        }
                    }
                mediana(chegadas)
            }
        return "| ${tipo.name.lowercase()} | ${fmt(xp.average())} | " + ate.joinToString(" | ") + " |"
    }

    /** A mediana das partidas de chegada; quem não chegou conta como "depois do fim". */
    private fun mediana(chegadas: List<Int?>): String {
        val ordenadas = chegadas.sortedWith(nullsLast(naturalOrder()))
        return ordenadas[ordenadas.size / 2]?.toString() ?: "—"
    }

    /**
     * Quantas vezes algo acontece a cada 40 lances do jogador, uma partida típica: as simuladas
     * são mais longas que as de gente, porque os jogadores simulados demoram a dar mate.
     */
    private fun porQuarenta(
        partidas: List<PartidaSimulada>,
        contagem: (PartidaSimulada) -> Int,
    ): Double = LANCES_DE_UMA_PARTIDA * partidas.sumOf(contagem) / partidas.sumOf { it.lancesDoJogador }.toDouble()

    private fun vitoriasEmpatesDerrotas(partidas: List<PartidaSimulada>): String {
        val v = partidas.count { it.desfecho == Desfecho.VITORIA }
        val e = partidas.count { it.desfecho == Desfecho.EMPATE }
        return "${pct(v, partidas.size)}/${pct(e, partidas.size)}/${pct(partidas.size - v - e, partidas.size)}"
    }

    private fun pct(
        parte: Int,
        total: Int,
    ): String = String.format(Locale.ROOT, "%.0f", 100.0 * parte / total)

    private fun fmt(valor: Double): String = String.format(Locale.ROOT, "%.1f", valor)
}

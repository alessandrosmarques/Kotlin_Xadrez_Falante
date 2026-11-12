package io.github.alessandrosmarques.xadrezbruxo.regras.fim

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/** Meios-lances da regra dos 50 lances (50 de cada lado). */
private const val MEIOS_LANCES_CINQUENTA = 100

/** Meios-lances da regra dos 75 lances (75 de cada lado). */
private const val MEIOS_LANCES_SETENTA_E_CINCO = 150

private const val REPETICOES_TRIPLA = 3
private const val REPETICOES_QUINTUPLA = 5

/**
 * Decide se a partida acabou e que empates podem ser pedidos, olhando a posição atual e o
 * histórico (necessário para a repetição).
 *
 * Ordem de prioridade da FIDE: sem lance legal, é mate ou afogamento, e o mate vale mesmo que
 * coincida com a regra dos 75 lances ou a quíntupla repetição (FIDE 9.6). Depois vêm material
 * insuficiente, 75 lances e quíntupla repetição. Só quando nada disso encerra a partida as
 * reivindicações (50 lances, tripla repetição) ficam disponíveis.
 */
object Arbitro {
    /**
     * Situação depois do último lance. [historico] tem todas as posições da partida, da inicial
     * à atual (a última), na ordem em que aconteceram.
     */
    fun avaliar(historico: List<Posicao>): Situacao {
        val atual = requireNotNull(historico.lastOrNull()) { "o histórico precisa ter ao menos a posição atual" }
        val repeticoes = repeticoes(historico)
        val fim = fimDaPartida(atual) ?: fimPorRepeticaoOuContador(atual, repeticoes)
        if (fim != null) return Situacao(fim, emptySet())
        val reivindicacoes = mutableSetOf<Reivindicacao>()
        if (atual.meiosLances >= MEIOS_LANCES_CINQUENTA) reivindicacoes += Reivindicacao.CINQUENTA_LANCES
        if (repeticoes >= REPETICOES_TRIPLA) reivindicacoes += Reivindicacao.REPETICAO_TRIPLA
        return Situacao(null, reivindicacoes)
    }

    /**
     * Se nenhum lado tem peças para dar mate, nem com a ajuda do adversário: só reis, um bispo
     * ou um cavalo a mais, ou só bispos, todos em casas da mesma cor (FIDE 5.2.2). Rei e dois
     * cavalos contra rei não entra: o mate é possível se o outro errar.
     */
    fun materialInsuficiente(posicao: Posicao): Boolean {
        val outras = posicao.pecas.filter { (_, peca) -> peca.tipo != TipoPeca.REI }
        if (outras.any { (_, peca) -> peca.tipo !in listOf(TipoPeca.BISPO, TipoPeca.CAVALO) }) return false
        if (outras.size <= 1) return true
        val soBispos = outras.all { (_, peca) -> peca.tipo == TipoPeca.BISPO }
        return soBispos && outras.map { (casa, _) -> corDaCasa(casa) }.toSet().size == 1
    }

    /**
     * Se o lado [cor] ainda pode dar mate por alguma sequência de lances legais, usado quando o
     * tempo do outro lado acaba (FIDE 6.9): sem isso, a queda da bandeira é empate.
     *
     * Aproximação conservadora, como nos servidores de xadrez: só responde `false` quando é certo
     * (o lado só tem o rei, ou nenhum dos dois lados tem material, [materialInsuficiente]). Posições
     * mortas mais raras (peões travados, por exemplo) contam como mate possível.
     */
    fun podeDarMate(
        posicao: Posicao,
        cor: Cor,
    ): Boolean {
        val soRei = posicao.pecas.none { (_, peca) -> peca.cor == cor && peca.tipo != TipoPeca.REI }
        return !soRei && !materialInsuficiente(posicao)
    }

    /** Quantas vezes a posição atual já apareceu no [historico], contando ela mesma. */
    fun repeticoes(historico: List<Posicao>): Int {
        val atual = Zobrist.hash(historico.last())
        // Só posições com o mesmo contador zerado podem se repetir: captura e lance de peão não
        // voltam atrás, então basta olhar os últimos `meiosLances` meios-lances
        val janela = historico.takeLast(historico.last().meiosLances + 1)
        return janela.count { Zobrist.hash(it) == atual }
    }

    private fun fimDaPartida(atual: Posicao): FimDePartida? {
        if (GeradorLegal.lances(atual).isNotEmpty()) return null
        return if (Ataques.emXeque(atual)) FimDePartida.XequeMate(atual.vez.oposta) else FimDePartida.Afogamento
    }

    private fun fimPorRepeticaoOuContador(
        atual: Posicao,
        repeticoes: Int,
    ): FimDePartida? =
        when {
            materialInsuficiente(atual) -> FimDePartida.MaterialInsuficiente
            atual.meiosLances >= MEIOS_LANCES_SETENTA_E_CINCO -> FimDePartida.SetentaECincoLances
            repeticoes >= REPETICOES_QUINTUPLA -> FimDePartida.RepeticaoQuintupla
            else -> null
        }

    // Casa escura quando coluna + fileira é par (a1 é escura)
    private fun corDaCasa(casa: Casa): Int = (casa.coluna + casa.fileira) % 2
}

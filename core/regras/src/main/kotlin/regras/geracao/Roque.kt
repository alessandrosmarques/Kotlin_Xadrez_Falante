package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LADO
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LadoRoque
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/** Colunas que o roque usa (a = 0 … h = 7). */
private const val COLUNA_A = 0
private const val COLUNA_B = 1
private const val COLUNA_C = 2
private const val COLUNA_D = 3
private const val COLUNA_E = 4
private const val COLUNA_F = 5
private const val COLUNA_G = 6
private const val COLUNA_H = 7

/**
 * Geometria de um lado do roque, em colunas: onde está a torre, para onde o rei vai, as casas
 * que precisam estar vazias e as que o rei atravessa (e por isso não podem estar atacadas).
 */
private class LadoDoRoque(
    val lado: LadoRoque,
    val especial: LanceEspecial,
    val colunaTorre: Int,
    val colunaDestinoRei: Int,
    val colunasVazias: List<Int>,
    val colunasDoRei: List<Int>,
)

private val LADOS =
    listOf(
        LadoDoRoque(
            LadoRoque.CURTO,
            LanceEspecial.ROQUE_CURTO,
            colunaTorre = COLUNA_H,
            colunaDestinoRei = COLUNA_G,
            colunasVazias = listOf(COLUNA_F, COLUNA_G),
            colunasDoRei = listOf(COLUNA_F, COLUNA_G),
        ),
        // No roque longo a casa b precisa estar vazia (a torre passa por ela), mas pode estar
        // atacada: só as casas do rei contam (FIDE 3.8.2.2)
        LadoDoRoque(
            LadoRoque.LONGO,
            LanceEspecial.ROQUE_LONGO,
            colunaTorre = COLUNA_A,
            colunaDestinoRei = COLUNA_C,
            colunasVazias = listOf(COLUNA_B, COLUNA_C, COLUNA_D),
            colunasDoRei = listOf(COLUNA_D, COLUNA_C),
        ),
    )

/**
 * Roque (FIDE 3.8.2), com todas as condições conferidas aqui mesmo:
 * - o rei e a torre daquele lado ainda têm o direito (nunca se mexeram);
 * - as casas entre eles estão vazias;
 * - o rei não está em xeque, não atravessa casa atacada e não termina em casa atacada.
 *
 * As duas últimas dependem de ataque, por isso não ficam para o filtro de legalidade, que só
 * olha a casa de chegada.
 */
internal object Roque {
    /** Roques do rei na [origem], se ele for de quem joga e estiver na casa inicial. */
    fun lances(
        posicao: Posicao,
        origem: Casa,
    ): List<Lance> {
        val cor = posicao.vez
        val fileira = if (cor == Cor.BRANCA) 0 else LADO - 1
        val rei = Peca(cor, TipoPeca.REI)
        if (posicao[origem] != rei || origem != Casa.de(COLUNA_E, fileira)) return emptyList()
        if (Ataques.atacada(posicao, origem, cor.oposta)) return emptyList()
        return LADOS
            .filter { lado -> podeRocar(posicao, lado, fileira) }
            .map { lado -> Lance(origem, Casa.de(lado.colunaDestinoRei, fileira), especial = lado.especial) }
    }

    private fun podeRocar(
        posicao: Posicao,
        lado: LadoDoRoque,
        fileira: Int,
    ): Boolean {
        val cor = posicao.vez
        return posicao.roques.tem(cor, lado.lado) &&
            posicao[Casa.de(lado.colunaTorre, fileira)] == Peca(cor, TipoPeca.TORRE) &&
            lado.colunasVazias.all { posicao[Casa.de(it, fileira)] == null } &&
            lado.colunasDoRei.none { Ataques.atacada(posicao, Casa.de(it, fileira), cor.oposta) }
    }
}

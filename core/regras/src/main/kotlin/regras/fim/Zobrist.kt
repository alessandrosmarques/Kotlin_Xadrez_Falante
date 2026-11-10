package io.github.alessandrosmarques.xadrezbruxo.regras.fim

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LADO
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LadoRoque
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlin.random.Random

/**
 * Semente da tabela Zobrist. É fixa para que o hash de uma posição seja sempre o mesmo, em
 * qualquer aparelho e versão (partidas salvas e testes comparam hashes).
 */
private const val SEMENTE_ZOBRIST = 0x5842_5255_584FL

private const val CASAS = LADO * LADO

/**
 * Hash Zobrist da posição para detectar repetição (FIDE 9.2.3): duas posições são "a mesma" quando
 * têm as mesmas peças nas mesmas casas, a mesma vez, os mesmos direitos de roque e a mesma
 * possibilidade de captura en passant.
 *
 * Por isso a casa de en passant só entra no hash quando existe uma captura en passant legal: o
 * FEN marca a casa depois de todo avanço duplo, mas sem peão para capturar ela não muda os lances
 * possíveis e não pode separar duas posições iguais.
 */
object Zobrist {
    private val tabela = Random(SEMENTE_ZOBRIST)
    private val pecas = Array(Cor.entries.size * TipoPeca.entries.size) { LongArray(CASAS) { tabela.nextLong() } }
    private val vezDasPretas = tabela.nextLong()
    private val roques = LongArray(Cor.entries.size * LadoRoque.entries.size) { tabela.nextLong() }
    private val colunaEnPassant = LongArray(LADO) { tabela.nextLong() }

    /** Hash de 64 bits da [posicao]; posições iguais pela FIDE 9.2.3 têm o mesmo hash. */
    fun hash(posicao: Posicao): Long {
        var hash = 0L
        for ((casa, peca) in posicao.pecas) {
            val indicePeca = peca.cor.ordinal * TipoPeca.entries.size + peca.tipo.ordinal
            hash = hash xor pecas[indicePeca][casa.fileira * LADO + casa.coluna]
        }
        if (posicao.vez == Cor.PRETA) hash = hash xor vezDasPretas
        for (cor in Cor.entries) {
            for (lado in LadoRoque.entries) {
                if (posicao.roques.tem(cor, lado)) {
                    hash =
                        hash xor roques[cor.ordinal * LadoRoque.entries.size + lado.ordinal]
                }
            }
        }
        val enPassant = posicao.enPassant
        if (enPassant != null && temCapturaEnPassant(posicao)) hash = hash xor colunaEnPassant[enPassant.coluna]
        return hash
    }

    private fun temCapturaEnPassant(posicao: Posicao): Boolean =
        GeradorLegal.lances(posicao).any { it.especial == LanceEspecial.EN_PASSANT }
}

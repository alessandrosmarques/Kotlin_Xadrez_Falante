package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/**
 * Casas atacadas e xeque (FIDE 3.1.1: uma peça ataca a casa para onde poderia capturar).
 *
 * A busca parte da casa alvo para fora: procura um cavalo a um salto, um rei a um passo, um peão
 * na diagonal de trás e a primeira peça de cada linha. Assim não é preciso gerar os lances do
 * adversário inteiro só para saber se uma casa está atacada.
 */
object Ataques {
    /** Se alguma peça de [atacante] ataca a [casa], esteja ela vazia ou ocupada. */
    fun atacada(
        posicao: Posicao,
        casa: Casa,
        atacante: Cor,
    ): Boolean =
        atacadaPorPeao(posicao, casa, atacante) ||
            temNoSalto(posicao, casa, SALTOS_CAVALO, Peca(atacante, TipoPeca.CAVALO)) ||
            temNoSalto(posicao, casa, DIRECOES_TODAS, Peca(atacante, TipoPeca.REI)) ||
            temNaLinha(posicao, casa, DIRECOES_RETAS, atacante, TipoPeca.TORRE) ||
            temNaLinha(posicao, casa, DIRECOES_DIAGONAIS, atacante, TipoPeca.BISPO)

    /** Se o rei de [cor] está em xeque. Sem rei dessa cor (só em teste), não há xeque. */
    fun emXeque(
        posicao: Posicao,
        cor: Cor = posicao.vez,
    ): Boolean {
        val rei = posicao.casaDoRei(cor) ?: return false
        return atacada(posicao, rei, cor.oposta)
    }

    // O peão branco ataca para o norte, então quem ataca a casa está na diagonal ao sul dela
    private fun atacadaPorPeao(
        posicao: Posicao,
        casa: Casa,
        atacante: Cor,
    ): Boolean {
        val atras = if (atacante == Cor.BRANCA) SUL else NORTE
        val peao = Peca(atacante, TipoPeca.PEAO)
        return listOf(LESTE, OESTE).any { lado -> casa.deslocar(atras + lado)?.let { posicao[it] } == peao }
    }

    private fun temNoSalto(
        posicao: Posicao,
        casa: Casa,
        deslocamentos: List<Int>,
        peca: Peca,
    ): Boolean = deslocamentos.any { delta -> casa.deslocar(delta)?.let { posicao[it] } == peca }

    /** Se a primeira peça em alguma das [direcoes] é de [atacante] e do [tipo] dado ou dama. */
    private fun temNaLinha(
        posicao: Posicao,
        casa: Casa,
        direcoes: List<Int>,
        atacante: Cor,
        tipo: TipoPeca,
    ): Boolean =
        direcoes.any { delta ->
            val primeira = primeiraPeca(posicao, casa, delta)
            primeira != null && primeira.cor == atacante && (primeira.tipo == tipo || primeira.tipo == TipoPeca.DAMA)
        }

    private fun primeiraPeca(
        posicao: Posicao,
        casa: Casa,
        delta: Int,
    ): Peca? {
        var atual = casa.deslocar(delta)
        while (atual != null) {
            posicao[atual]?.let { return it }
            atual = atual.deslocar(delta)
        }
        return null
    }
}

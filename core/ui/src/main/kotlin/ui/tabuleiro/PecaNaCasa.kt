package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca

/**
 * Uma peça para o [Tabuleiro] desenhar. Coluna e fileira são as do xadrez, sempre do ponto de
 * vista das brancas (a1 = coluna 0, fileira 0); o tabuleiro cuida de girar.
 *
 * @property coluna de 0 (a) a 7 (h).
 * @property fileira de 0 (1ª) a 7 (8ª).
 * @property skin o visual da peça (passo 56).
 * @property nome o nome do personagem, para o leitor de tela (passo 57); `null` sem personagem.
 */
data class PecaNaCasa(
    val coluna: Int,
    val fileira: Int,
    val figura: FiguraPeca,
    val lado: LadoPeca,
    val expressao: Expressao = Expressao.doWireframe(figura, lado),
    val skin: SkinPeca = SkinPeca.CLASSICA,
    val nome: String? = null,
) {
    init {
        require(coluna in 0 until CASAS && fileira in 0 until CASAS) { "casa fora do tabuleiro: ($coluna, $fileira)" }
    }
}

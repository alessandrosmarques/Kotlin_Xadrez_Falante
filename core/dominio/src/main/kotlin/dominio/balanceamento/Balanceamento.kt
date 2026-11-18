package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ConfiguracaoCpl
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade

/**
 * Os números de jogo do `balanceamento.json` (regra 3 do CLAUDE.md), já validados: os níveis da
 * IA (passo 32), a avaliação dos lances (passo 34) e o modelo de personalidade (doc 05, passo 36).
 *
 * @property niveisIa a escada da IA, do mais fraco ao mais forte.
 * @property cpl profundidade e tempo-alvo da análise dos lances do jogador.
 * @property personalidade confiança, moral, recusa, sabedoria e XP.
 */
data class Balanceamento(
    val niveisIa: List<NivelIa>,
    val cpl: ConfiguracaoCpl,
    val personalidade: BalanceamentoDaPersonalidade,
) {
    /** O nível de número [numero]. */
    fun nivelIa(numero: Int): NivelIa =
        requireNotNull(niveisIa.find { it.numero == numero }) { "nível da IA inexistente: $numero" }
}

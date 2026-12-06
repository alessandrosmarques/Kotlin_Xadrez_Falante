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
 * @property falas quanto as peças comentam a partida (02/12/2026).
 */
data class Balanceamento(
    val niveisIa: List<NivelIa>,
    val cpl: ConfiguracaoCpl,
    val personalidade: BalanceamentoDaPersonalidade,
    val falas: BalanceamentoDasFalas,
) {
    /** O nível de número [numero]. */
    fun nivelIa(numero: Int): NivelIa =
        requireNotNull(niveisIa.find { it.numero == numero }) { "nível da IA inexistente: $numero" }
}

/**
 * Os números das falas (02/12/2026).
 *
 * @property chanceDeComentarOLance a chance, de 0 a 1, de a peça comentar um lance calmo
 *   ([io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala.LANCE]): comentar todo
 *   lance enche a tela de balões.
 */
data class BalanceamentoDasFalas(val chanceDeComentarOLance: Double)

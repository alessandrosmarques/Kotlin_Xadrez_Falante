package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa

/**
 * Os números de jogo do `balanceamento.json` (regra 3 do CLAUDE.md), já validados. Hoje só os
 * níveis da IA (passo 32); os números da personalidade (doc 05) entram no passo 36.
 *
 * @property niveisIa a escada da IA, do mais fraco ao mais forte.
 */
data class Balanceamento(val niveisIa: List<NivelIa>) {
    /** O nível de número [numero]. */
    fun nivelIa(numero: Int): NivelIa =
        requireNotNull(niveisIa.find { it.numero == numero }) { "nível da IA inexistente: $numero" }
}

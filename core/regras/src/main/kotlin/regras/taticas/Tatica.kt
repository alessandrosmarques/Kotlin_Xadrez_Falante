package io.github.alessandrosmarques.xadrezbruxo.regras.taticas

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/**
 * Padrão tático encontrado numa posição, sempre a favor de uma cor (a que pode tirar proveito).
 * Alimenta as dicas e as falas (doc 05, doc 06): "o cavalo está pendurado", "cuidado com o garfo".
 */
sealed interface Tatica {
    /** Uma peça ataca ao mesmo tempo duas ou mais peças adversárias que valem a pena. */
    data class Garfo(
        val atacante: Casa,
        val alvos: List<Casa>,
    ) : Tatica

    /**
     * Uma peça de longo alcance prende uma peça adversária ([cravada]) na frente de outra mais
     * valiosa ([protegida]). Na cravada [absoluta] a protegida é o rei e a cravada nem pode sair.
     */
    data class Cravada(
        val cravadora: Casa,
        val cravada: Casa,
        val protegida: Casa,
        val absoluta: Boolean,
    ) : Tatica

    /** Peça adversária atacada e sem nenhuma defesa: pode ser capturada de graça. */
    data class PecaPendurada(val casa: Casa) : Tatica

    /** O [lance] daria xeque-mate se fosse a vez de quem ameaça. */
    data class AmeacaDeMate(val lance: Lance) : Tatica

    /**
     * Uma peça própria ([frente]) tapa a linha de uma peça de longo alcance ([escondida]) até um
     * alvo adversário valioso ([alvo]): mexer a da frente descobre o ataque.
     */
    data class AtaqueDescoberto(
        val frente: Casa,
        val escondida: Casa,
        val alvo: Casa,
    ) : Tatica
}

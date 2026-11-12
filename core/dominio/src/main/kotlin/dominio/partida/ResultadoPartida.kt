package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.fim.FimDePartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/** Como a partida terminou. */
sealed interface ResultadoPartida {
    /** Xeque-mate: [vencedor] ganhou. */
    data class XequeMate(val vencedor: Cor) : ResultadoPartida

    /** O lado [perdedor] abandonou; o outro ganhou. */
    data class Abandono(val perdedor: Cor) : ResultadoPartida {
        /** Quem ganhou com o abandono. */
        val vencedor: Cor
            get() = perdedor.oposta
    }

    /** O tempo do lado [perdedor] acabou e o outro ainda podia dar mate (FIDE 6.9). */
    data class TempoEsgotado(val perdedor: Cor) : ResultadoPartida {
        /** Quem ganhou no tempo. */
        val vencedor: Cor
            get() = perdedor.oposta
    }

    /** Empate pelo [motivo]. */
    data class Empate(val motivo: MotivoEmpate) : ResultadoPartida

    /** Notação do PGN: `1-0`, `0-1` ou `1/2-1/2`. */
    val notacaoPgn: String
        get() =
            when (this) {
                is XequeMate -> pontos(vencedor)
                is Abandono -> pontos(vencedor)
                is TempoEsgotado -> pontos(vencedor)
                is Empate -> "1/2-1/2"
            }

    private fun pontos(vencedor: Cor) = if (vencedor == Cor.BRANCA) "1-0" else "0-1"

    /** Conversão dos fins automáticos das regras. */
    companion object {
        /** Resultado do fim que as regras detectaram sozinhas. */
        fun de(fim: FimDePartida): ResultadoPartida =
            when (fim) {
                is FimDePartida.XequeMate -> XequeMate(fim.vencedor)
                FimDePartida.Afogamento -> Empate(MotivoEmpate.AFOGAMENTO)
                FimDePartida.MaterialInsuficiente -> Empate(MotivoEmpate.MATERIAL_INSUFICIENTE)
                FimDePartida.SetentaECincoLances -> Empate(MotivoEmpate.SETENTA_E_CINCO_LANCES)
                FimDePartida.RepeticaoQuintupla -> Empate(MotivoEmpate.REPETICAO_QUINTUPLA)
            }
    }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor

/**
 * O que o jogador escolheu no menu para a partida nova. O `:app` transforma isto na rota da
 * partida (as features não se conhecem, doc 04).
 *
 * @property girar girar o tabuleiro a cada lance (só no modo 2 jogadores, RF-12).
 * @property nivelIa número do nível da IA (passo 33), ou 0 para 2 jogadores no mesmo aparelho.
 * @property cor a cor do jogador contra a IA.
 */
data class EscolhaDaPartida(
    val controle: ControleDeTempo,
    val girar: Boolean,
    val nivelIa: Int = 0,
    val cor: EscolhaDeCor = EscolhaDeCor.BRANCAS,
) {
    /** Se a partida é contra o computador. */
    val contraIa: Boolean
        get() = nivelIa > 0

    /** Guarda a escolha no estado salvo da tela (rotação, processo recriado) pelos códigos estáveis. */
    companion object {
        /** Saver do `rememberSaveable`. */
        val Saver: Saver<EscolhaDaPartida, Any> =
            listSaver(
                save = { listOf(it.controle.codigo, it.girar, it.nivelIa, it.cor.codigo) },
                restore = {
                    EscolhaDaPartida(
                        controle = ControleDeTempo.doCodigo(it[0] as String),
                        girar = it[1] as Boolean,
                        nivelIa = it[2] as Int,
                        cor = EscolhaDeCor.doCodigo(it[3] as String),
                    )
                },
            )
    }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResultadoDoGesto
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.SelecaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Tabuleiro

/**
 * Tabuleiro da partida com seleção e movimento (passo 21): tocar na origem e depois no destino,
 * ou arrastar. Mostra seleção, destinos, capturas e o último lance, e vibra de leve ao mover.
 *
 * A seleção é estado só da tela (some se a posição mudar); a posição e o histórico são de quem
 * chama, que recebe cada lance em [aoJogar].
 */
@Composable
fun TabuleiroDaPartida(
    posicao: Posicao,
    aoJogar: (Lance) -> Unit,
    modifier: Modifier = Modifier,
    ultimoLance: Lance? = null,
    girado: Boolean = false,
) {
    var selecao by remember(posicao) { mutableStateOf(SelecaoDeLance()) }
    val vibracao = LocalHapticFeedback.current
    val pecas = remember(posicao) { pecasDaPosicao(posicao) }

    fun aplicar(resultado: ResultadoDoGesto) {
        selecao = resultado.selecao
        resultado.lance?.let { lance ->
            // Resposta imediata ao toque (doc 15 §13); vibração não exige permissão
            vibracao.performHapticFeedback(HapticFeedbackType.Confirm)
            aoJogar(lance)
        }
    }

    Tabuleiro(
        pecas = pecas,
        modifier = modifier,
        girado = girado,
        destaques = destaquesDe(selecao, ultimoLance),
        aoTocar = { casa -> aplicar(selecao.tocar(posicao, casa.paraCasa())) },
        aoPegar = { casa -> selecao = selecao.pegar(posicao, casa.paraCasa()) },
        aoSoltar = { _, destino -> aplicar(selecao.soltar(destino?.paraCasa())) },
    )
}

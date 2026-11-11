package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.TabuleiroDaPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Identificador do tabuleiro para testes de UI e o Macrobenchmark (passo 22). */
const val TAG_TABULEIRO = "tabuleiro"

/** Tamanho do nome de uma casa em UCI ("e2"): o lance "e2e4" é origem + destino. */
private const val CASA_UCI = 2

/**
 * Tela da partida. Por enquanto mostra o tabuleiro jogável dos dois lados (passo 21); o layout
 * completo do wireframe `docs/visual/wireframe-partida.jpg` chega nos passos seguintes.
 *
 * TODO(passo-24): o estado da partida (posição, histórico) vai para o `PartidaViewModel`; até lá
 * fica aqui, salvo em FEN e UCI para sobreviver à rotação da tela.
 */
@Composable
fun TelaPartida(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fen by rememberSaveable { mutableStateOf(Fen.escrever(Posicao.inicial())) }
    var ultimoUci by rememberSaveable { mutableStateOf<String?>(null) }
    val posicao = remember(fen) { Fen.ler(fen).valorOuNull() ?: Posicao.inicial() }
    val ultimoLance = remember(ultimoUci) { ultimoUci?.let(::lanceDoUci) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(vertical = Medidas.margemTela)
                // As testTags viram resource-id: o Macrobenchmark acha o tabuleiro de fora do app
                .semantics { testTagsAsResourceId = true },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.partida_titulo),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
        TabuleiroDaPartida(
            modifier = Modifier.testTag(TAG_TABULEIRO),
            posicao = posicao,
            ultimoLance = ultimoLance,
            aoJogar = { lance ->
                fen = Fen.escrever(posicao.aplicar(lance))
                ultimoUci = lance.uci
            },
        )
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        BotaoXadrezBruxo(
            texto = stringResource(R.string.partida_voltar),
            onClick = onVoltar,
        )
    }
}

/** Origem e destino do lance em UCI, só para destacar o último lance. */
private fun lanceDoUci(uci: String): Lance? {
    val origem = Casa.doNome(uci.take(CASA_UCI))
    val destino = Casa.doNome(uci.drop(CASA_UCI).take(CASA_UCI))
    return if (origem != null && destino != null && origem != destino) Lance(origem, destino) else null
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviaTelaPartida() {
    XadrezBruxoTheme {
        TelaPartida(onVoltar = {})
    }
}

package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.TabuleiroDaPartida
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Identificador do tabuleiro para testes de UI e o Macrobenchmark (passo 22). */
const val TAG_TABULEIRO = "tabuleiro"

/**
 * Tela da partida, ligada ao [PartidaViewModel] (passo 24). O layout completo do wireframe
 * `docs/visual/wireframe-partida.jpg` chega nos passos seguintes.
 */
@Composable
fun TelaPartida(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PartidaViewModel = viewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    ConteudoDaPartida(estado, onIntent = viewModel::processar, onVoltar = onVoltar, modifier = modifier)
}

/** Conteúdo sem estado da tela da partida: recebe o [estado] e devolve as ações em [onIntent]. */
@Composable
fun ConteudoDaPartida(
    estado: PartidaUiState,
    onIntent: (PartidaIntent) -> Unit,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            posicao = estado.posicao,
            ultimoLance = estado.ultimoLance,
            aoJogar = { lance -> onIntent(PartidaIntent.Jogar(lance)) },
        )
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        Row(horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem)) {
            BotaoXadrezBruxo(
                texto = stringResource(R.string.partida_desfazer),
                onClick = { onIntent(PartidaIntent.Desfazer) },
            )
            BotaoXadrezBruxo(
                texto = stringResource(R.string.partida_voltar),
                onClick = onVoltar,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviaTelaPartida() {
    XadrezBruxoTheme {
        ConteudoDaPartida(EstadoPartida.doHistorico().paraUiState(), onIntent = {}, onVoltar = {})
    }
}

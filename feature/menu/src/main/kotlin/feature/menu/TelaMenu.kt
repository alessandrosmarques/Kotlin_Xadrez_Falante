package io.github.alessandrosmarques.xadrezbruxo.feature.menu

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/**
 * Tela inicial. Por enquanto só leva à partida; nova partida com modo, cor e nível,
 * e a primeira partida guiada, entram no passo 52.
 */
@Composable
fun TelaMenu(
    onNovaPartida: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(Medidas.margemTela),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.menu_titulo),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.menu_subtitulo),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        BotaoXadrezBruxo(
            texto = stringResource(R.string.menu_nova_partida),
            onClick = onNovaPartida,
            destaque = true,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviaTelaMenu() {
    XadrezBruxoTheme {
        TelaMenu(onNovaPartida = {})
    }
}

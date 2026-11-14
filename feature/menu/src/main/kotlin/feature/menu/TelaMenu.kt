package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/**
 * Tela inicial, ligada ao [MenuViewModel]: mostra "Continuar partida" quando há uma em andamento
 * gravada no aparelho (passo 27, RF-07).
 *
 * @param onNovaPartida recebe o ritmo escolhido e se o tabuleiro gira a cada lance.
 * @param onContinuar abre a partida em andamento.
 * @param onHistorico abre a lista de partidas jogadas (passo 28).
 */
@Composable
fun TelaMenu(
    onNovaPartida: (controle: ControleDeTempo, girar: Boolean) -> Unit,
    onContinuar: () -> Unit,
    onHistorico: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MenuViewModel = hiltViewModel(),
) {
    val podeContinuar by viewModel.podeContinuar.collectAsStateWithLifecycle()
    ConteudoDoMenu(podeContinuar, onNovaPartida, onContinuar, onHistorico, modifier)
}

/**
 * Conteúdo sem estado do menu, com a partida de 2 jogadores no mesmo aparelho (passo 25): escolha
 * do relógio (RF-06) e do giro do tabuleiro (RF-12). Modo contra a IA, cor e nível, e a primeira
 * partida guiada, entram no passo 52.
 *
 * @param podeContinuar há partida em andamento: "Continuar partida" aparece em destaque.
 */
@Composable
fun ConteudoDoMenu(
    podeContinuar: Boolean,
    onNovaPartida: (controle: ControleDeTempo, girar: Boolean) -> Unit,
    onContinuar: () -> Unit,
    onHistorico: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var controle by rememberSaveable { mutableStateOf(ControleDeTempo.SEM_RELOGIO) }
    var girar by rememberSaveable { mutableStateOf(false) }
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
        Titulo()
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        if (podeContinuar) {
            BotaoXadrezBruxo(stringResource(R.string.menu_continuar), onContinuar, destaque = true)
            Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        }
        EscolhaDoRelogio(controle, aoEscolher = { controle = it })
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
        OpcaoDeGirar(girar, aoMudar = { girar = it })
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        // Com partida para continuar, a nova deixa de ser a ação principal
        BotaoXadrezBruxo(
            texto = stringResource(R.string.menu_nova_partida),
            onClick = { onNovaPartida(controle, girar) },
            destaque = !podeContinuar,
        )
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
        BotaoXadrezBruxo(stringResource(R.string.menu_historico), onHistorico)
    }
}

/** Nome do jogo e o subtítulo, em Kalam. */
@Composable
private fun Titulo() {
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
}

@Composable
private fun EscolhaDoRelogio(
    escolhido: ControleDeTempo,
    aoEscolher: (ControleDeTempo) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.menu_relogio),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2, Alignment.CenterHorizontally),
        ) {
            ControleDeTempo.entries.forEach { controle ->
                FilterChip(
                    selected = controle == escolhido,
                    onClick = { aoEscolher(controle) },
                    label = { Text(nomeDo(controle)) },
                )
            }
        }
    }
}

@Composable
private fun nomeDo(controle: ControleDeTempo): String =
    if (controle.temRelogio) {
        stringResource(R.string.menu_relogio_ritmo, controle.minutos, controle.incrementoSegundos)
    } else {
        stringResource(R.string.menu_relogio_sem)
    }

@Composable
private fun OpcaoDeGirar(
    girar: Boolean,
    aoMudar: (Boolean) -> Unit,
) {
    Row(
        // A linha inteira é o alvo de toque, não só o interruptor (doc 15 §13)
        modifier = Modifier.toggleable(value = girar, role = Role.Switch, onValueChange = aoMudar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
    ) {
        Switch(checked = girar, onCheckedChange = null)
        Text(
            text = stringResource(R.string.menu_girar),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviaTelaMenu() {
    XadrezBruxoTheme {
        ConteudoDoMenu(podeContinuar = true, onNovaPartida = { _, _ -> }, onContinuar = {}, onHistorico = {})
    }
}

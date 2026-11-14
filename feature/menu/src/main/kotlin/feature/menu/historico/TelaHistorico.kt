package io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.NomesDoPgn
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResumoDePartida
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.R
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Identificador de cada cartão da lista, seguido do id da partida (testes). */
const val TAG_PARTIDA_NO_HISTORICO = "historico-partida-"

/**
 * Histórico de partidas (passo 28, RF-08), ligado ao [HistoricoViewModel]: compartilha o PGN de
 * uma partida ou de todas pelo Sharesheet.
 *
 * @param compartilhar recebe o contexto, o nome do arquivo, o PGN e o título do Sharesheet; trocado
 * nos testes de tela, que não abrem o Sharesheet de verdade.
 */
@Composable
fun TelaHistorico(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoricoViewModel = hiltViewModel(),
    compartilhar: (Context, String, String, String) -> Unit = ::compartilharPgn,
) {
    val partidas by viewModel.partidas.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val nomes = nomesDoPgn()
    val titulo = stringResource(R.string.historico_compartilhar_titulo)
    ConteudoDoHistorico(
        partidas = partidas,
        aoCompartilhar = { id ->
            escopo.launch {
                viewModel.pgnDa(id, nomes)?.let { compartilhar(contexto, "xadrezbruxo-$id.pgn", it, titulo) }
            }
        },
        aoCompartilharTodas = {
            escopo.launch { compartilhar(contexto, "xadrezbruxo-partidas.pgn", viewModel.pgnDeTodas(nomes), titulo) }
        },
        onVoltar = onVoltar,
        modifier = modifier,
    )
}

/** Cabeçalhos do PGN no idioma do app. */
@Composable
private fun nomesDoPgn() =
    NomesDoPgn(
        evento = stringResource(R.string.pgn_evento_local),
        local = stringResource(R.string.menu_titulo),
        brancas = stringResource(R.string.pgn_brancas),
        pretas = stringResource(R.string.pgn_pretas),
    )

/**
 * Conteúdo sem estado do histórico: cada partida num cartão (data, como terminou, lances e ritmo)
 * com o botão de compartilhar o PGN.
 *
 * @param partidas a lista, ou `null` enquanto carrega.
 */
@Composable
fun ConteudoDoHistorico(
    partidas: List<ResumoDePartida>?,
    aoCompartilhar: (Long) -> Unit,
    aoCompartilharTodas: () -> Unit,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                .padding(Medidas.margemTela),
        verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
        ) {
            BotaoXadrezBruxo(stringResource(R.string.historico_voltar), onVoltar, compacto = true)
            Text(
                text = stringResource(R.string.historico_titulo),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        when {
            partidas == null -> Unit
            partidas.isEmpty() -> ListaVazia()
            else -> ListaDePartidas(partidas, aoCompartilhar, aoCompartilharTodas)
        }
    }
}

@Composable
private fun ListaVazia() {
    Text(
        text = stringResource(R.string.historico_vazio),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun ListaDePartidas(
    partidas: List<ResumoDePartida>,
    aoCompartilhar: (Long) -> Unit,
    aoCompartilharTodas: () -> Unit,
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem)) {
        item {
            BotaoXadrezBruxo(
                stringResource(R.string.historico_compartilhar_todas),
                aoCompartilharTodas,
                Modifier.fillMaxWidth(),
            )
        }
        items(partidas, key = { it.id }) { partida ->
            CartaoDaPartida(partida, aoCompartilhar = { aoCompartilhar(partida.id) })
        }
    }
}

@Composable
private fun CartaoDaPartida(
    partida: ResumoDePartida,
    aoCompartilhar: () -> Unit,
) {
    CartaoXadrezBruxo(
        Modifier
            .fillMaxWidth()
            .testTag(TAG_PARTIDA_NO_HISTORICO + partida.id),
    ) {
        Text(
            text = dataDa(partida),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = comoTerminou(partida),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.historico_detalhes, lances(partida.meiosLances), ritmo(partida.controle)),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        BotaoXadrezBruxo(stringResource(R.string.historico_compartilhar), aoCompartilhar, Modifier.fillMaxWidth())
    }
}

private val FORMATO_DATA = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)

private fun dataDa(partida: ResumoDePartida): String =
    Instant.ofEpochMilli(partida.iniciadaEm).atZone(ZoneId.systemDefault()).format(FORMATO_DATA)

@Composable
private fun lances(meiosLances: Int): String {
    val completos = (meiosLances + 1) / 2
    return pluralStringResource(R.plurals.historico_lances, completos, completos)
}

@Composable
private fun ritmo(controle: ControleDeTempo): String =
    if (controle.temRelogio) {
        stringResource(R.string.menu_relogio_ritmo, controle.minutos, controle.incrementoSegundos)
    } else {
        stringResource(R.string.menu_relogio_sem)
    }

@Composable
private fun comoTerminou(partida: ResumoDePartida): String {
    val resultado = partida.resultado
    return when {
        resultado == null && partida.emAndamento -> stringResource(R.string.historico_em_andamento)
        resultado == null -> stringResource(R.string.historico_interrompida)
        else -> textoDoResultado(resultado)
    }
}

@Composable
private fun textoDoResultado(resultado: ResultadoPartida): String =
    when (resultado) {
        is ResultadoPartida.XequeMate -> {
            vitoria(resultado.vencedor, R.string.historico_motivo_mate)
        }

        is ResultadoPartida.Abandono -> {
            vitoria(resultado.vencedor, R.string.historico_motivo_desistencia)
        }

        is ResultadoPartida.TempoEsgotado -> {
            vitoria(resultado.vencedor, R.string.historico_motivo_tempo)
        }

        is ResultadoPartida.Empate -> {
            stringResource(
                R.string.historico_empate,
                stringResource(motivoDoEmpate(resultado.motivo)),
            )
        }
    }

@Composable
private fun vitoria(
    cor: Cor,
    motivo: Int,
): String {
    val lado = stringResource(if (cor == Cor.BRANCA) R.string.historico_brancas else R.string.historico_pretas)
    return stringResource(R.string.historico_vitoria, lado, stringResource(motivo))
}

private fun motivoDoEmpate(motivo: MotivoEmpate): Int =
    when (motivo) {
        MotivoEmpate.AFOGAMENTO -> R.string.historico_empate_afogamento
        MotivoEmpate.MATERIAL_INSUFICIENTE -> R.string.historico_empate_material
        MotivoEmpate.SETENTA_E_CINCO_LANCES -> R.string.historico_empate_75_lances
        MotivoEmpate.REPETICAO_QUINTUPLA -> R.string.historico_empate_quintupla
        MotivoEmpate.CINQUENTA_LANCES -> R.string.historico_empate_50_lances
        MotivoEmpate.REPETICAO_TRIPLA -> R.string.historico_empate_tripla
        MotivoEmpate.ACORDO -> R.string.historico_empate_acordo
        MotivoEmpate.TEMPO_SEM_MATERIAL -> R.string.historico_empate_tempo
    }

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun PreviaHistorico() {
    XadrezBruxoTheme {
        ConteudoDoHistorico(
            partidas =
                listOf(
                    ResumoDePartida(
                        id = 2,
                        iniciadaEm = 1_762_950_000_000,
                        controle = ControleDeTempo.CINCO_MAIS_TRES,
                        meiosLances = 4,
                        resultado = ResultadoPartida.XequeMate(Cor.PRETA),
                        emAndamento = false,
                    ),
                    ResumoDePartida(
                        id = 1,
                        iniciadaEm = 1_762_940_000_000,
                        controle = ControleDeTempo.SEM_RELOGIO,
                        meiosLances = 31,
                        resultado = null,
                        emAndamento = false,
                    ),
                ),
            aoCompartilhar = {},
            aoCompartilharTodas = {},
            onVoltar = {},
        )
    }
}

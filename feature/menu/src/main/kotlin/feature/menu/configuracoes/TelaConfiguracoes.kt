package io.github.alessandrosmarques.xadrezbruxo.feature.menu.configuracoes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.R
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.nomeDoTema
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Tabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.TemaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.posicaoInicialDoWireframe
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Tempo que o fluxo continua ativo depois que a tela some. */
private const val ESPERA_AO_SAIR_MS = 5_000L

/** Largura da prévia do tabuleiro: dá para ver as cores sem tomar a tela. */
private val LarguraDaPrevia = 240.dp

/** As configurações do jogador (passo 55): lidas e gravadas no DataStore. */
@HiltViewModel
class ConfiguracoesViewModel
    @Inject
    constructor(private val repositorio: RepositorioDeConfiguracoes) :
    ViewModel() {
        /** As configurações gravadas, ou `null` enquanto carregam. */
        val configuracoes: StateFlow<Configuracoes?> =
            repositorio.configuracoes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), null)

        /** Grava a [mudanca]. */
        fun mudar(mudanca: (Configuracoes) -> Configuracoes) {
            viewModelScope.launch { repositorio.atualizar(mudanca) }
        }
    }

/** A tela de configurações e créditos (passo 55), ligada ao [ConfiguracoesViewModel]. */
@Composable
fun TelaConfiguracoes(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConfiguracoesViewModel = hiltViewModel(),
) {
    val configuracoes by viewModel.configuracoes.collectAsStateWithLifecycle()
    ConteudoDasConfiguracoes(configuracoes, viewModel::mudar, onVoltar, modifier)
}

/**
 * Conteúdo sem estado das configurações (passo 55):
 * - falas: frequência (RF-34) e áudio (ADR-007);
 * - jogo: recusas (Q3), girar o tabuleiro (RF-12) e reduzir animações (doc 13);
 * - créditos e licenças (RF-46).
 *
 * Cada mudança é gravada na hora e vale na próxima partida aberta.
 */
@Composable
fun ConteudoDasConfiguracoes(
    configuracoes: Configuracoes?,
    aoMudar: ((Configuracoes) -> Configuracoes) -> Unit,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Medidas.margemTela),
        verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Titulo(stringResource(R.string.config_titulo))
        if (configuracoes != null) {
            Falas(configuracoes, aoMudar)
            Jogo(configuracoes, aoMudar)
            TemaDoTabuleiroNaTela(configuracoes, aoMudar)
        }
        Creditos()
        BotaoXadrezBruxo(stringResource(R.string.config_voltar), onVoltar, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
}

@Composable
private fun Secao(texto: String) {
    Text(texto, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun Falas(
    configuracoes: Configuracoes,
    aoMudar: ((Configuracoes) -> Configuracoes) -> Unit,
) {
    Secao(stringResource(R.string.config_falas))
    Text(stringResource(R.string.config_frequencia), style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem)) {
        FrequenciaDeFalas.entries.forEach { frequencia ->
            FilterChip(
                selected = configuracoes.frequenciaDeFalas == frequencia,
                onClick = { aoMudar { it.copy(frequenciaDeFalas = frequencia) } },
                label = { Text(stringResource(nomeDa(frequencia))) },
            )
        }
    }
    Text(stringResource(explicacaoDa(configuracoes.frequenciaDeFalas)), style = MaterialTheme.typography.bodyMedium)
    Chave(
        stringResource(R.string.config_audio),
        stringResource(R.string.config_audio_explicacao),
        configuracoes.audioDasFalas,
    ) { ligado ->
        aoMudar { it.copy(audioDasFalas = ligado) }
    }
}

@Composable
private fun Jogo(
    configuracoes: Configuracoes,
    aoMudar: ((Configuracoes) -> Configuracoes) -> Unit,
) {
    Secao(stringResource(R.string.config_jogo))
    Chave(
        stringResource(R.string.config_recusas),
        stringResource(R.string.config_recusas_explicacao),
        configuracoes.recusasLigadas,
    ) { ligado ->
        aoMudar { it.copy(recusasLigadas = ligado) }
    }
    Chave(
        stringResource(R.string.config_girar),
        stringResource(R.string.config_girar_explicacao),
        configuracoes.girarTabuleiro,
    ) { ligado ->
        aoMudar { it.copy(girarTabuleiro = ligado) }
    }
    Chave(
        stringResource(R.string.config_animacoes),
        stringResource(R.string.config_animacoes_explicacao),
        configuracoes.reduzirAnimacoes,
    ) { ligado ->
        aoMudar { it.copy(reduzirAnimacoes = ligado) }
    }
}

/** O tema do tabuleiro (passo 56, RF-43), com uma prévia do tabuleiro escolhido. */
@Composable
private fun TemaDoTabuleiroNaTela(
    configuracoes: Configuracoes,
    aoMudar: ((Configuracoes) -> Configuracoes) -> Unit,
) {
    Secao(stringResource(R.string.config_tabuleiro))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem)) {
        TemaDoTabuleiro.entries.forEach { tema ->
            FilterChip(
                selected = configuracoes.temaDoTabuleiro == tema,
                onClick = { aoMudar { it.copy(temaDoTabuleiro = tema) } },
                label = { Text(nomeDoTema(tema.paraDesenho())) },
            )
        }
    }
    Text(stringResource(R.string.config_tabuleiro_explicacao), style = MaterialTheme.typography.bodyMedium)
    val pecas = remember { posicaoInicialDoWireframe() }
    Box(Modifier.width(LarguraDaPrevia).clearAndSetSemantics {}) {
        Tabuleiro(pecas, tema = configuracoes.temaDoTabuleiro.paraDesenho())
    }
}

/** O tema das configurações no desenho do `:core:ui` (os dois não se conhecem, doc 04). */
private fun TemaDoTabuleiro.paraDesenho(): TemaTabuleiro =
    when (this) {
        TemaDoTabuleiro.PAPEL -> TemaTabuleiro.PAPEL
        TemaDoTabuleiro.NOITE -> TemaTabuleiro.NOITE
    }

/** Uma chave liga/desliga com o rótulo e a explicação; a linha inteira é tocável. */
@Composable
private fun Chave(
    rotulo: String,
    explicacao: String,
    ligado: Boolean,
    aoMudar: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = ligado, role = Role.Switch, onValueChange = aoMudar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
    ) {
        Column(Modifier.weight(1f)) {
            Text(rotulo, style = MaterialTheme.typography.bodyLarge)
            Text(explicacao, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = ligado, onCheckedChange = null)
    }
}

/** Créditos e licenças (RF-46): o jogo e o Stockfish em GPLv3, as fontes em OFL e o código. */
@Composable
private fun Creditos() {
    Secao(stringResource(R.string.config_creditos))
    CartaoXadrezBruxo(Modifier.fillMaxWidth()) {
        listOf(
            R.string.creditos_jogo,
            R.string.creditos_stockfish,
            R.string.creditos_arte,
            R.string.creditos_fontes,
            R.string.creditos_bibliotecas,
            R.string.creditos_codigo,
        ).forEach { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
    }
}

private fun nomeDa(frequencia: FrequenciaDeFalas): Int =
    when (frequencia) {
        FrequenciaDeFalas.POUCA -> R.string.config_frequencia_pouca
        FrequenciaDeFalas.NORMAL -> R.string.config_frequencia_normal
        FrequenciaDeFalas.MUITA -> R.string.config_frequencia_muita
    }

private fun explicacaoDa(frequencia: FrequenciaDeFalas): Int =
    when (frequencia) {
        FrequenciaDeFalas.POUCA -> R.string.config_frequencia_pouca_explicacao
        FrequenciaDeFalas.NORMAL -> R.string.config_frequencia_normal_explicacao
        FrequenciaDeFalas.MUITA -> R.string.config_frequencia_muita_explicacao
    }

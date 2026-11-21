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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.nomeDoNivelIa
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/**
 * Tela inicial, ligada ao [MenuViewModel]: mostra "Continuar partida" quando há uma em andamento
 * gravada no aparelho (passo 27, RF-07).
 *
 * @param onNovaPartida recebe a escolha do jogador: ritmo, giro e, contra a IA, nível e cor.
 * @param onContinuar abre a partida em andamento.
 * @param onHistorico abre a lista de partidas jogadas (passo 28).
 * @param onExercito abre a tela do exército do perfil que joga (passo 54).
 * @param onConfiguracoes abre as configurações e os créditos (passo 55).
 */
@Composable
fun TelaMenu(
    onNovaPartida: (EscolhaDaPartida) -> Unit,
    onContinuar: () -> Unit,
    onHistorico: () -> Unit,
    modifier: Modifier = Modifier,
    onExercito: () -> Unit = {},
    onConfiguracoes: () -> Unit = {},
    viewModel: MenuViewModel = hiltViewModel(),
) {
    val podeContinuar by viewModel.podeContinuar.collectAsStateWithLifecycle()
    val perfis by viewModel.perfisNoMenu.collectAsStateWithLifecycle()
    val girar by viewModel.girarTabuleiro.collectAsStateWithLifecycle()
    ConteudoDoMenu(
        podeContinuar,
        viewModel.niveisIa,
        onNovaPartida,
        onContinuar,
        onHistorico,
        modifier,
        perfis = perfis,
        aoEscolherPerfil = viewModel::escolherPerfil,
        aoCriarPerfil = viewModel::criarPerfil,
        onExercito = onExercito,
        onConfiguracoes = onConfiguracoes,
        girarPadrao = girar,
        aoMudarGirar = viewModel::girar,
    )
}

/**
 * Conteúdo sem estado do menu: o adversário (2 jogadores no mesmo aparelho ou o computador, com
 * nível e cor, passo 33, RF-10), o relógio (RF-06) e, com 2 jogadores, o giro do tabuleiro
 * (RF-12). No topo, o perfil que joga, com a troca e a criação de perfis (passo 53).
 *
 * @param podeContinuar há partida em andamento: "Continuar partida" aparece em destaque.
 * @param niveisIa os níveis da IA, do mais fraco ao mais forte.
 * @param perfis os perfis do aparelho; vazio, o botão do perfil não aparece.
 * @param girarPadrao o "Girar o tabuleiro" gravado (passo 55). Ele chega depois da primeira
 *   composição e vale para o modo 2 jogadores; mudar no menu grava por [aoMudarGirar].
 */
@Composable
fun ConteudoDoMenu(
    podeContinuar: Boolean,
    niveisIa: List<NivelIa>,
    onNovaPartida: (EscolhaDaPartida) -> Unit,
    onContinuar: () -> Unit,
    onHistorico: () -> Unit,
    modifier: Modifier = Modifier,
    perfis: PerfisNoMenu = PerfisNoMenu(),
    aoEscolherPerfil: (Long) -> Unit = {},
    aoCriarPerfil: (String) -> Unit = {},
    onExercito: () -> Unit = {},
    onConfiguracoes: () -> Unit = {},
    girarPadrao: Boolean = false,
    aoMudarGirar: (Boolean) -> Unit = {},
) {
    var escolha by rememberSaveable(stateSaver = EscolhaDaPartida.Saver) {
        mutableStateOf(EscolhaDaPartida(ControleDeTempo.SEM_RELOGIO, girar = false))
    }
    // O nível fica guardado mesmo voltando para 2 jogadores, para não perder a escolha
    var nivel by rememberSaveable { mutableStateOf(niveisIa.firstOrNull()?.numero ?: 0) }
    LaunchedEffect(girarPadrao) { if (!escolha.contraIa) escolha = escolha.copy(girar = girarPadrao) }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                // Com as opções da IA abertas, o menu passa da altura de um celular pequeno
                .verticalScroll(rememberScrollState())
                .padding(Medidas.margemTela),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Cabecalho(perfis, aoEscolherPerfil, aoCriarPerfil, onContinuar.takeIf { podeContinuar })
        OpcoesDaPartida(
            escolha,
            niveisIa,
            nivel,
            aoMudar = { nova ->
                if (nova.girar != escolha.girar && !nova.contraIa) aoMudarGirar(nova.girar)
                escolha = nova
            },
            aoEscolherNivel = { nivel = it },
        )
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
        // Com partida para continuar, a nova deixa de ser a ação principal
        BotaoXadrezBruxo(
            texto = stringResource(R.string.menu_nova_partida),
            onClick = { onNovaPartida(if (escolha.contraIa) escolha.copy(nivelIa = nivel) else escolha) },
            destaque = !podeContinuar,
        )
        OutrasTelas(onHistorico, onExercito, onConfiguracoes)
    }
}

/** O título, o perfil que joga (passo 53) e, se há partida em andamento, o "Continuar" em destaque. */
@Composable
private fun Cabecalho(
    perfis: PerfisNoMenu,
    aoEscolherPerfil: (Long) -> Unit,
    aoCriarPerfil: (String) -> Unit,
    onContinuar: (() -> Unit)?,
) {
    Titulo()
    Spacer(modifier = Modifier.height(Medidas.espacoItem))
    EscolhaDoPerfil(perfis, aoEscolherPerfil, aoCriarPerfil)
    Spacer(modifier = Modifier.height(Medidas.espacoBloco))
    if (onContinuar != null) {
        BotaoXadrezBruxo(stringResource(R.string.menu_continuar), onContinuar, destaque = true)
        Spacer(modifier = Modifier.height(Medidas.espacoBloco))
    }
}

/** Os botões das outras telas: partidas jogadas, exército (passo 54) e configurações (passo 55). */
@Composable
private fun OutrasTelas(
    onHistorico: () -> Unit,
    onExercito: () -> Unit,
    onConfiguracoes: () -> Unit,
) {
    listOf(
        R.string.menu_historico to onHistorico,
        R.string.menu_exercito to onExercito,
        R.string.menu_configuracoes to onConfiguracoes,
    ).forEach { (texto, aoTocar) ->
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
        BotaoXadrezBruxo(stringResource(texto), aoTocar)
    }
}

/**
 * Adversário, nível e cor (contra a IA), relógio e giro (com 2 jogadores). A [escolha] marca o
 * modo pelo `nivelIa` (0 = 2 jogadores); o nível escolhido fica em [nivel] até voltar à IA.
 */
@Composable
private fun OpcoesDaPartida(
    escolha: EscolhaDaPartida,
    niveisIa: List<NivelIa>,
    nivel: Int,
    aoMudar: (EscolhaDaPartida) -> Unit,
    aoEscolherNivel: (Int) -> Unit,
) {
    EscolhaDoAdversario(
        contraIa = escolha.contraIa,
        podeIa = niveisIa.isNotEmpty(),
        aoEscolher = { contraIa -> aoMudar(escolha.copy(nivelIa = if (contraIa) nivel else 0, girar = false)) },
    )
    Spacer(modifier = Modifier.height(Medidas.espacoItem))
    if (escolha.contraIa) {
        EscolhaDoNivel(niveisIa, nivel, aoEscolher = aoEscolherNivel)
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
        EscolhaDaCor(escolha.cor, aoEscolher = { aoMudar(escolha.copy(cor = it)) })
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
    }
    EscolhaDoRelogio(escolha.controle, aoEscolher = { aoMudar(escolha.copy(controle = it)) })
    // Contra a IA o jogador fica sempre embaixo: girar só faz sentido com 2 jogadores
    if (!escolha.contraIa) {
        Spacer(modifier = Modifier.height(Medidas.espacoItem))
        OpcaoDeGirar(escolha.girar, aoMudar = { aoMudar(escolha.copy(girar = it)) })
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
private fun EscolhaDoAdversario(
    contraIa: Boolean,
    podeIa: Boolean,
    aoEscolher: (Boolean) -> Unit,
) {
    GrupoDeOpcoes(stringResource(R.string.menu_adversario)) {
        FilterChip(
            selected = !contraIa,
            onClick = { aoEscolher(false) },
            label = { Text(stringResource(R.string.menu_dois_jogadores)) },
        )
        if (podeIa) {
            FilterChip(
                selected = contraIa,
                onClick = { aoEscolher(true) },
                label = { Text(stringResource(R.string.menu_contra_ia)) },
            )
        }
    }
}

@Composable
private fun EscolhaDoNivel(
    niveis: List<NivelIa>,
    escolhido: Int,
    aoEscolher: (Int) -> Unit,
) {
    GrupoDeOpcoes(stringResource(R.string.menu_nivel)) {
        niveis.forEach { nivel ->
            FilterChip(
                selected = nivel.numero == escolhido,
                onClick = { aoEscolher(nivel.numero) },
                label = { Text(nomeDoNivelIa(nivel.id)) },
            )
        }
    }
}

@Composable
private fun EscolhaDaCor(
    escolhida: EscolhaDeCor,
    aoEscolher: (EscolhaDeCor) -> Unit,
) {
    GrupoDeOpcoes(stringResource(R.string.menu_sua_cor)) {
        EscolhaDeCor.entries.forEach { cor ->
            FilterChip(
                selected = cor == escolhida,
                onClick = { aoEscolher(cor) },
                label = { Text(nomeDa(cor)) },
            )
        }
    }
}

@Composable
private fun nomeDa(cor: EscolhaDeCor): String =
    stringResource(
        when (cor) {
            EscolhaDeCor.BRANCAS -> R.string.menu_cor_brancas
            EscolhaDeCor.PRETAS -> R.string.menu_cor_pretas
            EscolhaDeCor.ALEATORIA -> R.string.menu_cor_aleatoria
        },
    )

/** Título e uma fileira de opções, que quebra linha em telas estreitas. */
@Composable
private fun GrupoDeOpcoes(
    titulo: String,
    opcoes: @Composable () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2, Alignment.CenterHorizontally),
        ) {
            opcoes()
        }
    }
}

@Composable
private fun EscolhaDoRelogio(
    escolhido: ControleDeTempo,
    aoEscolher: (ControleDeTempo) -> Unit,
) {
    GrupoDeOpcoes(stringResource(R.string.menu_relogio)) {
        ControleDeTempo.entries.forEach { controle ->
            FilterChip(
                selected = controle == escolhido,
                onClick = { aoEscolher(controle) },
                label = { Text(nomeDo(controle)) },
            )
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
        ConteudoDoMenu(
            podeContinuar = true,
            niveisIa = listOf(NivelIa(1, "aprendiz", ForcaIa.Habilidade(0), movetimeMs = 100, tempoMaximoMs = 500)),
            onNovaPartida = {},
            onContinuar = {},
            onHistorico = {},
        )
    }
}

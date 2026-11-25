package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.AssuntoDoGuia
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.GuiaNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.TempoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.CartaoDeResultado
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.DialogoDesistir
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.DialogoEmpate
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.FaixaDeLances
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.IconeMenu
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.PainelDaPecaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.PainelJogador
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.TabuleiroDaPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.paraTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.textoDaDica
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui.textoDoResultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.FonteLimitada
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.nomeDoNivelIa
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.FalaNoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Identificador do tabuleiro para testes de UI e o Macrobenchmark (passo 22). */
const val TAG_TABULEIRO = "tabuleiro"

/** Identificador da faixa com o fim da partida. */
const val TAG_RESULTADO = "resultado"

/** Identificador da faixa com a dica da peça (passo 41). */
const val TAG_DICA = "dica"

/** Identificador do aviso de falha do motor, com "Tentar de novo" (passo 33). */
const val TAG_FALHA_IA = "falha-ia"

/** Espaço interno da faixa de resultado. */
private val RespiroDaFaixa = 8.dp

/**
 * Espaço sempre reservado para a faixa sob o tabuleiro: ela aparece e some (recusa, dica,
 * resultado), e o tabuleiro não pode pular sob o dedo do jogador quando isso acontece.
 */
private val AlturaDaFaixa = 44.dp

/**
 * Tela da partida, ligada ao [PartidaViewModel]. O relógio só corre com a tela visível: ao ir
 * para segundo plano a partida pausa sozinha.
 */
@Composable
fun TelaPartida(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PartidaViewModel = hiltViewModel(),
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.processar(PartidaIntent.Retomar)
        onStopOrDispose { viewModel.processar(PartidaIntent.Pausar) }
    }
    ConteudoDaPartida(estado, onIntent = viewModel::processar, onVoltar = onVoltar, modifier = modifier)
}

/** Diálogo aberto sobre a partida. */
private enum class DialogoAberto { DESISTIR, EMPATE }

/**
 * Conteúdo sem estado da tela da partida: painel de cada lado com a vez e o relógio (passo 25),
 * tabuleiro (girado para as pretas quando pedido) e as ações Desfazer, Empate e Desistir. No fim
 * da partida abre o cartão de resultado (passo 26); "Ver tabuleiro" o fecha e deixa a posição
 * final à vista. Contra a IA (passo 33), o painel do computador mostra o nível e "pensando…", o
 * tabuleiro trava na vez dele e uma falha do motor aparece com "Tentar de novo". O botão "Dica"
 * (passo 41) vem destacado, como no wireframe, e a dica aparece na faixa sob o tabuleiro. Recebe o
 * [estado] e devolve as ações em [onIntent].
 */
@Composable
fun ConteudoDaPartida(
    estado: PartidaUiState,
    onIntent: (PartidaIntent) -> Unit,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Embaixo fica o lado de quem está com o aparelho: brancas, ou quem joga se o tabuleiro gira
    val embaixo = if (estado.girado) Cor.PRETA else Cor.BRANCA
    var dialogo by rememberSaveable { mutableStateOf<DialogoAberto?>(null) }
    // Cada fim de partida abre o cartão de novo; a chave volta a false na partida seguinte
    var mostrarCartao by rememberSaveable(estado.resultado != null) { mutableStateOf(true) }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
                // Em tela baixa (ou fonte grande) o painel da peça e as ações continuam alcançáveis
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Medidas.margemTela, vertical = Medidas.espacoItem)
                // As testTags viram resource-id: o Macrobenchmark acha o tabuleiro de fora do app
                .semantics { testTagsAsResourceId = true },
        // Espaço curto entre os blocos: com o painel da peça, a tela inteira cabe sem rolar (wireframe).
        // Alinhado pelo topo: o painel da peça e a faixa aparecem e somem, e o tabuleiro não pode pular
        verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2, Alignment.Top),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconeMenu(stringResource(R.string.partida_abrir_menu), aoTocar = onVoltar)
            Painel(estado, embaixo.oposta, Modifier.weight(1f))
        }
        FaixaDeLances(estado.lancesSan)
        Tabuleiro(estado, onIntent)
        EspacoDaFaixa(estado, onIntent)
        if (estado.falhaIa && estado.resultado == null) AvisoDeFalhaDaIa { onIntent(PartidaIntent.TentarDeNovo) }
        Painel(estado, embaixo, comMoral = true)
        estado.personalidade.painel?.let { PainelDaPecaTela(it) }
        Acoes(
            estado = estado,
            aoDesfazer = { onIntent(PartidaIntent.Desfazer) },
            aoPedirDica = { onIntent(PartidaIntent.PedirDica) },
            aoAbrir = { dialogo = it },
            aoNovaPartida = { onIntent(PartidaIntent.NovaPartida) },
            aoVerResultado = { mostrarCartao = true },
        )
    }
    if (mostrarCartao) DialogoDeResultado(estado, onIntent, onVoltar, aoFechar = { mostrarCartao = false })
    Dialogos(dialogo.takeIf { estado.resultado == null }, estado, onIntent, aoFechar = { dialogo = null })
}

/** A faixa sob o tabuleiro (resultado, recusa, dica), num espaço sempre reservado. */
@Composable
private fun EspacoDaFaixa(
    estado: PartidaUiState,
    onIntent: (PartidaIntent) -> Unit,
) {
    Box(Modifier.fillMaxWidth().heightIn(min = AlturaDaFaixa), contentAlignment = Alignment.Center) {
        estado.resultado?.let { FaixaDeAviso(textoDoResultado(it), TAG_RESULTADO) }
        when {
            estado.resultado != null -> Unit
            estado.guia != null -> PularGuia(estado.guia, onIntent)
            else -> FaixaDaDica(estado)
        }
    }
}

/** Cartão de resultado sobre a tela; fechar (ou "Ver tabuleiro") deixa a posição final à vista. */
@Composable
private fun DialogoDeResultado(
    estado: PartidaUiState,
    onIntent: (PartidaIntent) -> Unit,
    onVoltar: () -> Unit,
    aoFechar: () -> Unit,
) {
    val resultado = estado.resultado ?: return
    Dialog(onDismissRequest = aoFechar) {
        CartaoDeResultado(
            resultado = resultado,
            lances = estado.lancesCompletos,
            aoNovaPartida = { onIntent(PartidaIntent.NovaPartida) },
            aoVerTabuleiro = aoFechar,
            aoMenu = onVoltar,
            resumo = estado.resumo,
        )
    }
}

@Composable
private fun Dialogos(
    dialogo: DialogoAberto?,
    estado: PartidaUiState,
    onIntent: (PartidaIntent) -> Unit,
    aoFechar: () -> Unit,
) {
    when (dialogo) {
        DialogoAberto.DESISTIR -> {
            DialogoDesistir(
                aoDesistir = { cor ->
                    aoFechar()
                    onIntent(PartidaIntent.Abandonar(cor))
                },
                aoFechar = aoFechar,
                corDoJogador = estado.corDaIa?.oposta,
            )
        }

        DialogoAberto.EMPATE -> {
            DialogoEmpate(
                quemOferece = estado.vez,
                pedidos = estado.empatesDisponiveis,
                aoAceitar = {
                    aoFechar()
                    onIntent(PartidaIntent.CombinarEmpate)
                },
                aoPedir = { pedido ->
                    aoFechar()
                    onIntent(PartidaIntent.PedirEmpate(pedido))
                },
                aoFechar = aoFechar,
                contraIa = estado.contraIa,
            )
        }

        null -> {}
    }
}

@Composable
private fun Painel(
    estado: PartidaUiState,
    cor: Cor,
    modifier: Modifier = Modifier,
    comMoral: Boolean = false,
) {
    val daVez = estado.resultado == null && estado.vez == cor
    val ehIa = estado.corDaIa == cor
    PainelJogador(
        cor = cor,
        daVez = daVez,
        emXeque = daVez && estado.emXeque,
        tempoMs = estado.tempo?.de(cor),
        correndo = daVez && estado.tempo?.correndo == true,
        modifier = modifier,
        nivelIa = estado.nivelIaId?.takeIf { ehIa }?.let { nomeDoNivelIa(it) },
        pensando = ehIa && estado.pensando,
        // A moral fica no painel de baixo, do lado de quem segura o aparelho (wireframe)
        moral = estado.personalidade.moral.takeIf { comMoral },
    )
}

@Composable
private fun Tabuleiro(
    estado: PartidaUiState,
    onIntent: (PartidaIntent) -> Unit,
) {
    TabuleiroDaPartida(
        modifier = Modifier.testTag(TAG_TABULEIRO),
        posicao = estado.posicao,
        ultimoLance = estado.ultimoLance,
        girado = estado.girado,
        interativo = estado.tabuleiroLiberado,
        aoJogar = { lance -> onIntent(PartidaIntent.Jogar(lance)) },
        aoSelecionar = { casa -> onIntent(PartidaIntent.SelecionarPeca(casa)) },
        chaveDaSelecao = estado.chaveDaSelecao,
        rostos = estado.personalidade.rostos,
        skins = estado.personalidade.skins,
        nomes = estado.personalidade.nomes,
        animacoesReduzidas = estado.animacoesReduzidas,
        // O guia (passo 52) fala por cima de tudo: enquanto ele está na tela, a partida espera
        fala = falaDoTabuleiro(estado),
        aoFecharFala = { onIntent(if (estado.guia != null) PartidaIntent.AvancarGuia else PartidaIntent.FecharBalao) },
    )
}

/**
 * O que a peça disse: a recusa (o jogador precisa saber por que a peça não foi), a dica ou
 * "pensando" enquanto o motor responde, e a reclamação; nada quando ela não disse nada.
 */
@Composable
private fun FaixaDaDica(estado: PartidaUiState) {
    val aviso = estado.aviso
    val texto =
        when {
            aviso?.recusou == true -> stringResource(R.string.partida_peca_recusou, aviso.quem)
            estado.buscandoDica -> stringResource(R.string.partida_dica_pensando)
            estado.dica != null -> textoDaDica(estado.dica)
            aviso?.cedeu == true -> stringResource(R.string.partida_peca_cedeu, aviso.quem)
            aviso != null -> stringResource(R.string.partida_peca_reclamou, aviso.quem)
            else -> return
        }
    FaixaDeAviso(texto, TAG_DICA)
}

/** O motor não respondeu: aviso e "Tentar de novo", sem perder a partida (doc 15 §6). */
@Composable
private fun AvisoDeFalhaDaIa(aoTentarDeNovo: () -> Unit) {
    Row(
        modifier = Modifier.testTag(TAG_FALHA_IA),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
    ) {
        Text(
            text = stringResource(R.string.partida_ia_falhou),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
        )
        BotaoXadrezBruxo(stringResource(R.string.partida_tentar_de_novo), aoTentarDeNovo, compacto = true)
    }
}

/** Faixa escura sob o tabuleiro, como o aviso de recusa do wireframe. */
@Composable
private fun FaixaDeAviso(
    texto: String,
    tag: String,
) {
    Text(
        text = texto,
        modifier =
            Modifier
                .background(MaterialTheme.colorScheme.onBackground, MaterialTheme.shapes.medium)
                .padding(horizontal = Medidas.margemTela, vertical = RespiroDaFaixa)
                .testTag(tag),
        // Letra média: o aviso cabe numa linha e não empurra as ações para fora da tela
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.surface,
        textAlign = TextAlign.Center,
    )
}

/**
 * Fileira de ações do wireframe: Dica (destacada), Desfazer, Empate e Desistir; no fim, Nova
 * partida e Resultado. A Dica só vale na vez do jogador.
 */
@Composable
private fun Acoes(
    estado: PartidaUiState,
    aoDesfazer: () -> Unit,
    aoPedirDica: () -> Unit,
    aoAbrir: (DialogoAberto) -> Unit,
    aoNovaPartida: () -> Unit,
    aoVerResultado: () -> Unit,
) {
    // Com a fonte grande do sistema (passo 57), os quatro botões cortariam o texto: aqui a fonte
    // cresce só até 130 %, e o texto ainda encolhe para caber
    FonteLimitada { FileiraDeAcoes(estado, aoDesfazer, aoPedirDica, aoAbrir, aoNovaPartida, aoVerResultado) }
}

@Composable
@Suppress("LongParameterList") // As mesmas ações de Acoes, que só limita a fonte
private fun FileiraDeAcoes(
    estado: PartidaUiState,
    aoDesfazer: () -> Unit,
    aoPedirDica: () -> Unit,
    aoAbrir: (DialogoAberto) -> Unit,
    aoNovaPartida: () -> Unit,
    aoVerResultado: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem)) {
        val largura = Modifier.weight(1f)
        if (estado.resultado == null) {
            BotaoXadrezBruxo(
                stringResource(R.string.partida_dica),
                { if (estado.tabuleiroLiberado) aoPedirDica() },
                largura,
                destaque = true,
                compacto = true,
            )
            BotaoXadrezBruxo(stringResource(R.string.partida_desfazer), aoDesfazer, largura, compacto = true)
            BotaoXadrezBruxo(
                stringResource(R.string.partida_empate),
                { aoAbrir(DialogoAberto.EMPATE) },
                largura,
                compacto = true,
            )
            BotaoXadrezBruxo(stringResource(R.string.partida_desistir), {
                aoAbrir(DialogoAberto.DESISTIR)
            }, largura, compacto = true)
        } else {
            BotaoXadrezBruxo(
                stringResource(R.string.partida_nova),
                aoNovaPartida,
                largura,
                destaque = true,
                compacto = true,
            )
            BotaoXadrezBruxo(stringResource(R.string.partida_ver_resultado), aoVerResultado, largura, compacto = true)
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun PreviaTelaPartida() {
    XadrezBruxoTheme {
        val estado =
            EstadoPartida
                .doHistorico()
                .paraUiState(tempo = TempoNaTela(brancasMs = 522_000, pretasMs = 555_000, correndo = true))
        ConteudoDaPartida(estado, onIntent = {}, onVoltar = {})
    }
}

/** Identificador do botão de pular a primeira partida guiada, para os testes. */
const val TAG_PULAR_GUIA = "pular-guia"

/** O balão do tabuleiro: o passo do guia, se houver; senão, a fala da peça. */
@Composable
private fun falaDoTabuleiro(estado: PartidaUiState): FalaNoTabuleiro? {
    val guia = estado.guia
    if (guia != null) return FalaNoTabuleiro(guia.casa.paraTabuleiro(), textoDoGuia(guia))
    return estado.balao?.let { FalaNoTabuleiro(it.casa.paraTabuleiro(), it.textoNaTela) }
}

/** A frase de cada passo do guia, com o nome de quem explica. */
@Composable
private fun textoDoGuia(guia: GuiaNaTela): String =
    stringResource(
        when (guia.assunto) {
            AssuntoDoGuia.OPINIAO -> R.string.guia_opiniao
            AssuntoDoGuia.CONFIANCA -> R.string.guia_confianca
            AssuntoDoGuia.RECUSA -> R.string.guia_recusa
            AssuntoDoGuia.DICA -> R.string.guia_dica
            AssuntoDoGuia.ROSTO -> R.string.guia_rosto
        },
        guia.quem,
    )

/** Na faixa, durante o guia: em que passo está e o botão de pular. */
@Composable
private fun PularGuia(
    guia: GuiaNaTela,
    onIntent: (PartidaIntent) -> Unit,
) {
    BotaoXadrezBruxo(
        stringResource(R.string.guia_pular, guia.numero, guia.total),
        { onIntent(PartidaIntent.PularGuia) },
        Modifier.testTag(TAG_PULAR_GUIA),
        compacto = true,
    )
}

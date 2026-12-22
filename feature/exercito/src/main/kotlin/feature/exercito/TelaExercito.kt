package io.github.alessandrosmarques.xadrezbruxo.feature.exercito

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.TAMANHO_DO_APELIDO
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BarraXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.DialogoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.nomeDaSkin
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.rostoPorCodigo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Identificador do botão de reiniciar o exército, para os testes. */
const val TAG_REINICIAR = "reiniciar-exercito"

/** Identificador do campo do apelido. */
const val TAG_APELIDO = "apelido"

/** Identificador da escolha da skin do exército inteiro. */
const val TAG_SKIN_DO_EXERCITO = "skin-do-exercito"

/** Identificador do botão que abre a voz do jogador da peça escolhida. */
const val TAG_GRAVAR_VOZ = "gravar-voz"

/** Estrelas da sabedoria: símbolos, não texto de idioma (o nível por extenso vai ao lado). */
private const val ESTRELA_CHEIA = "★"
private const val ESTRELA_VAZIA = "☆"

/** Confiança e moral vão de 0 a 100. */
private const val CEM = 100f

/** A tela do exército (passo 54), ligada ao [ExercitoViewModel]. */
@Composable
fun TelaExercito(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    onGravarVoz: (IdPersonagem) -> Unit = {},
    viewModel: ExercitoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ConteudoDoExercito(
        estado,
        viewModel::renomear,
        viewModel::reiniciar,
        onVoltar,
        modifier,
        viewModel::vestir,
        onGravarVoz,
    )
}

/**
 * Conteúdo sem estado da tela do exército (passo 54, doc 13): a moral e o histórico resumido, a
 * skin do exército inteiro (passo 56), a ficha de cada personagem com a skin dele e o botão de
 * renomear, e o reinício com confirmação (RF-45).
 *
 * @param aoVestir veste os personagens com a skin: um só, ou os 16 de uma vez.
 * @param aoGravarVoz abre a tela da voz do jogador para o personagem (ADR-012).
 */
@Composable
fun ConteudoDoExercito(
    estado: ExercitoNaTela?,
    aoRenomear: (IdPersonagem, String) -> Unit,
    aoReiniciar: () -> Unit,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    aoVestir: (List<IdPersonagem>, SkinDaPeca) -> Unit = { _, _ -> },
    aoGravarVoz: (IdPersonagem) -> Unit = {},
) {
    var renomeando by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmando by rememberSaveable { mutableStateOf(false) }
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
        Text(
            stringResource(R.string.exercito_titulo),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
        )
        if (estado != null) {
            Exercito(
                estado,
                aoVestir,
                aoRenomear = { renomeando = it.codigo },
                aoReiniciar = { confirmando = true },
                aoGravarVoz,
            )
        }
        BotaoXadrezBruxo(stringResource(R.string.exercito_voltar), onVoltar, Modifier.fillMaxWidth())
    }
    val emRenomeacao = estado?.fichas?.firstOrNull { it.id.codigo == renomeando }
    if (emRenomeacao != null) {
        Dialog(onDismissRequest = { renomeando = null }) {
            Renomear(emRenomeacao, aoRenomear = { aoRenomear(emRenomeacao.id, it) }, aoFechar = { renomeando = null })
        }
    }
    if (confirmando) {
        ConfirmarReinicio(aoReiniciar, aoFechar = { confirmando = false })
    }
}

/** O exército carregado: resumo, o carrossel das peças, a ficha da escolhida, a skin de todos e o reinício. */
@Composable
private fun Exercito(
    estado: ExercitoNaTela,
    aoVestir: (List<IdPersonagem>, SkinDaPeca) -> Unit,
    aoRenomear: (IdPersonagem) -> Unit,
    aoReiniciar: () -> Unit,
    aoGravarVoz: (IdPersonagem) -> Unit,
) {
    Resumo(estado)
    // Uma peça por vez (proposta aprovada em 01/12/2026): o carrossel escolhe, a ficha embaixo mostra
    var escolhida by rememberSaveable { mutableIntStateOf(0) }
    val indice = escolhida.coerceIn(0, estado.fichas.lastIndex)
    CarrosselDoExercito(estado.fichas, indice) { escolhida = it }
    val ficha = estado.fichas[indice]
    FichaDoPersonagem(ficha, { aoRenomear(ficha.id) }, { aoGravarVoz(ficha.id) }) { aoVestir(listOf(ficha.id), it) }
    SkinDoExercito(estado.fichas, aoVestir)
    BotaoXadrezBruxo(
        stringResource(R.string.exercito_reiniciar),
        aoReiniciar,
        Modifier.fillMaxWidth().testTag(TAG_REINICIAR),
    )
}

/** A confirmação do reinício (RF-45): nada muda sem o "Reiniciar". */
@Composable
private fun ConfirmarReinicio(
    aoReiniciar: () -> Unit,
    aoFechar: () -> Unit,
) {
    DialogoXadrezBruxo(
        titulo = stringResource(R.string.exercito_reiniciar_titulo),
        texto = stringResource(R.string.exercito_reiniciar_texto),
        aoFechar = aoFechar,
    ) {
        BotaoXadrezBruxo(stringResource(R.string.exercito_reiniciar_sim), {
            aoFechar()
            aoReiniciar()
        }, Modifier.fillMaxWidth())
        BotaoXadrezBruxo(stringResource(R.string.exercito_reiniciar_nao), aoFechar, Modifier.fillMaxWidth())
    }
}

/** A moral e o histórico resumido do exército. */
@Composable
private fun Resumo(estado: ExercitoNaTela) {
    val historico = estado.historico
    Text(
        stringResource(
            R.string.exercito_historico,
            historico.partidas,
            historico.vitorias,
            historico.empates,
            historico.derrotas,
        ),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.primary,
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
    ) {
        Text(stringResource(R.string.exercito_moral), style = MaterialTheme.typography.bodyLarge)
        BarraXadrezBruxo(estado.moral / CEM, CoresXadrezBruxo.AzulCaneta, Modifier.weight(1f))
        Text(stringResource(R.string.exercito_porcentagem, estado.moral), style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * A skin de todo o exército (passo 56, RF-41): a escolhida aparece marcada quando as 16 peças
 * usam a mesma; misturadas, nenhuma fica marcada.
 */
@Composable
private fun SkinDoExercito(
    fichas: List<FichaNaTela>,
    aoVestir: (List<IdPersonagem>, SkinDaPeca) -> Unit,
) {
    val todas = fichas.map { it.skin }.distinct().singleOrNull()
    CartaoXadrezBruxo(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.exercito_skin_todos), style = MaterialTheme.typography.titleMedium)
        val paraQuem = stringResource(R.string.exercito_skin_para_todos)
        EscolhaDaSkin(todas, paraQuem, Modifier.testTag(TAG_SKIN_DO_EXERCITO)) { skin ->
            aoVestir(fichas.map { it.id }, skin)
        }
    }
}

/**
 * As skins lado a lado, com a [atual] marcada (ou nenhuma, se `null`). Para o leitor de tela, cada
 * botão diz [paraQuem] ("Clássica para todo o exército"): os botões se repetem em cada ficha, e o
 * Accessibility Scanner aponta descrições iguais (passo 57).
 */
@Composable
private fun EscolhaDaSkin(
    atual: SkinDaPeca?,
    paraQuem: String,
    modifier: Modifier = Modifier,
    aoEscolher: (SkinDaPeca) -> Unit,
) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
    ) {
        SkinDaPeca.entries.forEach { skin ->
            val nome = nomeDaSkin(skin.paraDesenho())
            val descricao = stringResource(R.string.exercito_skin_para, nome, paraQuem)
            FilterChip(
                selected = atual == skin,
                onClick = { aoEscolher(skin) },
                label = { Text(nome) },
                modifier = Modifier.semantics { contentDescription = descricao },
            )
        }
    }
}

/**
 * A ficha de um personagem: retrato, nome, sotaque e temperamento, confiança, sabedoria, XP e skin,
 * e a entrada da voz do jogador (ADR-012).
 */
@Composable
private fun FichaDoPersonagem(
    ficha: FichaNaTela,
    aoRenomear: () -> Unit,
    aoGravarVoz: () -> Unit,
    aoVestir: (SkinDaPeca) -> Unit,
) {
    CartaoXadrezBruxo(Modifier.fillMaxWidth()) {
        // Os dados viram um item só para o leitor de tela, que começa pelo nome e pela casa: sozinhos,
        // "60 · neutro" e "nível 1" se repetiam de ficha em ficha (Accessibility Scanner, passo 57)
        Column(
            Modifier.semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
        ) {
            CabecalhoDaFicha(ficha)
            ConfiancaDaFicha(ficha)
            SabedoriaDaFicha(ficha)
        }
        val paraQuem = stringResource(R.string.exercito_skin_para_peca, ficha.nome, ficha.id.codigo)
        EscolhaDaSkin(ficha.skin, paraQuem, aoEscolher = aoVestir)
        BotaoXadrezBruxo(
            stringResource(R.string.exercito_renomear, ficha.nome),
            aoRenomear,
            Modifier.fillMaxWidth(),
        )
        // A voz do jogador (ADR-012): a peça passa a falar com a voz de quem joga
        BotaoXadrezBruxo(
            stringResource(R.string.exercito_gravar_voz, ficha.nome),
            aoGravarVoz,
            Modifier.fillMaxWidth().testTag(TAG_GRAVAR_VOZ),
        )
        DicaDoCarrossel()
    }
}

/**
 * Nome (com o do elenco, se renomeado), identidade, sotaque e temperamento. O retrato fica no
 * carrossel; ao trocar de peça, o leitor de tela anuncia a nova ficha.
 */
@Composable
private fun CabecalhoDaFicha(ficha: FichaNaTela) {
    Row(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ficha.nome, style = MaterialTheme.typography.titleLarge)
            if (ficha.nome != ficha.nomeDoElenco) {
                Text(
                    stringResource(R.string.exercito_nome_do_elenco, ficha.nomeDoElenco),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                stringResource(
                    R.string.exercito_identidade,
                    ficha.id.codigo,
                    ficha.sotaque,
                    ficha.temperamento.lowercase(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A confiança em barra, na cor da faixa, com o rótulo do humor. */
@Composable
private fun ConfiancaDaFicha(ficha: FichaNaTela) {
    val cor = corDaFaixa(ficha.faixa)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement =
            Arrangement.spacedBy(Medidas.espacoItem / 2),
    ) {
        BarraXadrezBruxo(ficha.confianca / CEM, cor, Modifier.weight(1f))
        Text(stringResource(R.string.exercito_confianca, ficha.confianca, rotuloDoHumor(ficha.humor)), color = cor)
    }
}

/** As estrelas da sabedoria e o XP até o próximo nível. */
@Composable
private fun SabedoriaDaFicha(ficha: FichaNaTela) {
    // Com a fonte grande (passo 57), o XP desce para a linha de baixo em vez de cobrir o nível
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            ESTRELA_CHEIA.repeat(ficha.nivel) + ESTRELA_VAZIA.repeat(ficha.niveis - ficha.nivel) + " " +
                stringResource(R.string.exercito_nivel, ficha.nivel),
            style = MaterialTheme.typography.bodyMedium,
            color = CoresXadrezBruxo.OuroTexto,
            maxLines = 1,
        )
        Text(
            ficha.xpDoProximo?.let { stringResource(R.string.exercito_xp, ficha.xp, it) }
                ?: stringResource(R.string.exercito_xp_maximo, ficha.xp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
        )
    }
}

/** O retrato: a peça com o rosto do humor, num círculo, como o painel da peça na partida. */
@Composable
internal fun RetratoDaFicha(
    tipo: TipoPeca,
    rosto: ExpressaoBase,
    skin: SkinDaPeca,
    tamanho: Dp,
    proporcao: Float = 2f,
) {
    Box(
        Modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(CoresXadrezBruxo.Neutro, CircleShape)
            .border(Medidas.contorno, MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.TopCenter,
    ) {
        PecaXadrezBruxo(
            figura = figuraDe(tipo),
            lado = LadoPeca.BRANCO,
            // A peça desenhada [proporcao] vezes o retrato e um pouco abaixo: mostra o rosto e o corpo
            modifier = Modifier.requiredHeight(tamanho * proporcao).offset(y = tamanho / 8),
            expressao = rosto.paraDesenho(),
            skin = skin.paraDesenho(),
        )
    }
}

/**
 * O campo do apelido (passo 54, RF-42): vazio, o personagem volta ao nome do elenco. Fica fora do
 * `Dialog` para ser testado: com campo de texto dentro dele, o Compose não fica ocioso no Robolectric.
 */
@Composable
internal fun Renomear(
    ficha: FichaNaTela,
    aoRenomear: (String) -> Unit,
    aoFechar: () -> Unit,
) {
    var nome by rememberSaveable { mutableStateOf(ficha.nome) }

    fun confirmar() {
        aoRenomear(nome)
        aoFechar()
    }
    CartaoXadrezBruxo {
        Text(
            stringResource(R.string.exercito_renomear_titulo, ficha.nomeDoElenco),
            style = MaterialTheme.typography.titleLarge,
        )
        OutlinedTextField(
            value = nome,
            onValueChange = { nome = it.take(TAMANHO_DO_APELIDO) },
            modifier = Modifier.fillMaxWidth().testTag(TAG_APELIDO),
            label = { Text(stringResource(R.string.exercito_apelido)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { confirmar() }),
        )
        BotaoXadrezBruxo(stringResource(R.string.exercito_salvar_nome), {
            confirmar()
        }, Modifier.fillMaxWidth(), destaque = true)
        BotaoXadrezBruxo(stringResource(R.string.exercito_cancelar), aoFechar, Modifier.fillMaxWidth())
    }
}

/** A confiança baixa em vermelho, a alta em verde e a do meio em azul caneta (doc 13). */
private fun corDaFaixa(faixa: FaixaDeComportamento): Color =
    when (faixa) {
        FaixaDeComportamento.LEAL -> CoresXadrezBruxo.VerdeTexto
        FaixaDeComportamento.NEUTRA -> CoresXadrezBruxo.AzulCaneta
        FaixaDeComportamento.DESCONFIADA, FaixaDeComportamento.REBELDE -> CoresXadrezBruxo.VermelhoTexto
    }

@Composable
private fun rotuloDoHumor(humor: Humor): String =
    stringResource(
        when (humor) {
            Humor.CONFIANTE -> R.string.humor_confiante
            Humor.NEUTRO -> R.string.humor_neutro
            Humor.DESCONFIADO -> R.string.humor_desconfiado
            Humor.BRAVO -> R.string.humor_bravo
            Humor.COM_MEDO -> R.string.humor_com_medo
        },
    )

private fun figuraDe(tipo: TipoPeca): FiguraPeca =
    when (tipo) {
        TipoPeca.REI -> FiguraPeca.REI
        TipoPeca.DAMA -> FiguraPeca.DAMA
        TipoPeca.TORRE -> FiguraPeca.TORRE
        TipoPeca.BISPO -> FiguraPeca.BISPO
        TipoPeca.CAVALO -> FiguraPeca.CAVALO
        TipoPeca.PEAO -> FiguraPeca.PEAO
    }

/** A skin gravada no desenho do `:core:ui` (os dois não se conhecem, doc 04). */
private fun SkinDaPeca.paraDesenho(): SkinPeca =
    when (this) {
        SkinDaPeca.CLASSICA -> SkinPeca.CLASSICA
        SkinDaPeca.BRUXARIA -> SkinPeca.BRUXARIA
    }

/** O rosto do catálogo no desenho; o retrato olha para quem segura o aparelho. */
private fun ExpressaoBase.paraDesenho(): Expressao =
    rostoPorCodigo(sobrancelha, boca, pose, olhar, palpebra, suor, embaixo = true)

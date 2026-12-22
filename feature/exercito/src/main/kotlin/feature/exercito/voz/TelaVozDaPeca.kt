package io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.EstadoDaGravacao
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.feature.exercito.R
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.DialogoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas

/** Identificador do cartão de cada fala, para os testes: `fala-` + o id da fala. */
fun tagDaFala(id: String): String = "fala-$id"

/** Identificador do "Apagar todas". */
const val TAG_APAGAR_TODAS = "apagar-todas-as-vozes"

private const val MS_POR_SEGUNDO = 1_000L

/** O que o jogador pode fazer na tela da voz (ADR-012), para o conteúdo não depender do ViewModel. */
data class AcoesDaVoz(
    val ouvirOriginal: (String) -> Unit = {},
    val ouvirMinha: (String) -> Unit = {},
    val gravar: (String) -> Unit = {},
    val parar: () -> Unit = {},
    val ouvirRascunho: () -> Unit = {},
    val salvar: () -> Unit = {},
    val regravar: () -> Unit = {},
    val descartar: () -> Unit = {},
    val apagar: (String) -> Unit = {},
    val apagarTodas: () -> Unit = {},
)

/**
 * A tela da voz de uma peça (ADR-012), ligada ao [VozDaPecaViewModel]: pede o microfone na hora de
 * gravar, com a explicação antes do pedido do Android, e para tudo quando a tela sai de vista.
 */
@Composable
fun TelaVozDaPeca(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VozDaPecaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    // A fala que espera a permissão para começar a gravar
    var pedindo by rememberSaveable { mutableStateOf<String?>(null) }
    var negada by rememberSaveable { mutableStateOf(false) }
    val permissao =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedida ->
            val fala = pedindo
            pedindo = null
            negada = !concedida
            if (concedida && fala != null) viewModel.gravar(fala)
        }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saiuDeVista() }

    ConteudoDaVozDaPeca(
        estado = estado,
        acoes =
            acoesDe(viewModel) { id ->
                val temMicrofone =
                    contexto.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                if (temMicrofone) viewModel.gravar(id) else pedindo = id
            },
        onVoltar = onVoltar,
        modifier = modifier,
        permissaoNegada = negada,
        aoAbrirAjustes = { abrirAjustesDoApp(contexto) },
    )
    if (pedindo != null) {
        ExplicarMicrofone(aoContinuar = { permissao.launch(Manifest.permission.RECORD_AUDIO) }, aoFechar = {
            pedindo =
                null
        })
    }
}

/** Os ajustes do app no Android, onde o jogador libera o microfone negado. */
private fun abrirAjustesDoApp(contexto: Context) {
    contexto.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null)),
    )
}

/** As ações da tela ligadas ao [viewModel]; gravar passa antes pela permissão do microfone. */
private fun acoesDe(
    viewModel: VozDaPecaViewModel,
    gravar: (String) -> Unit,
) = AcoesDaVoz(
    ouvirOriginal = viewModel::ouvirOriginal,
    ouvirMinha = viewModel::ouvirMinha,
    gravar = gravar,
    parar = viewModel::parar,
    ouvirRascunho = viewModel::ouvirRascunho,
    salvar = viewModel::salvar,
    regravar = viewModel::regravar,
    descartar = viewModel::descartar,
    apagar = viewModel::apagar,
    apagarTodas = viewModel::apagarTodas,
)

/** A explicação vem antes do pedido do Android, que só aparece uma ou duas vezes. */
@Composable
private fun ExplicarMicrofone(
    aoContinuar: () -> Unit,
    aoFechar: () -> Unit,
) {
    DialogoXadrezBruxo(
        titulo = stringResource(R.string.voz_permissao_titulo),
        texto = stringResource(R.string.voz_permissao_texto),
        aoFechar = aoFechar,
    ) {
        BotaoXadrezBruxo(
            stringResource(R.string.voz_permissao_continuar),
            aoContinuar,
            Modifier.fillMaxWidth(),
            destaque = true,
        )
        BotaoXadrezBruxo(stringResource(R.string.voz_permissao_agora_nao), aoFechar, Modifier.fillMaxWidth())
    }
}

/**
 * Conteúdo sem estado da tela da voz (ADR-012): o título, a explicação e o progresso, as falas por
 * situação e o "Apagar todas" com confirmação.
 */
@Composable
fun ConteudoDaVozDaPeca(
    estado: VozDaPecaNaTela?,
    acoes: AcoesDaVoz,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
    permissaoNegada: Boolean = false,
    aoAbrirAjustes: () -> Unit = {},
) {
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
        if (estado != null) {
            Cabecalho(estado)
            if (permissaoNegada) PermissaoNegada(aoAbrirAjustes)
            estado.grupos.forEach { grupo -> Grupo(grupo, estado, acoes) }
            if (estado.gravadas > 0) {
                BotaoXadrezBruxo(
                    stringResource(R.string.voz_apagar_todas, estado.nome),
                    { confirmando = true },
                    Modifier.fillMaxWidth().testTag(TAG_APAGAR_TODAS),
                )
            }
        }
        BotaoXadrezBruxo(stringResource(R.string.voz_voltar), onVoltar, Modifier.fillMaxWidth())
    }
    if (confirmando && estado != null) {
        ConfirmarApagarTodas(estado, acoes.apagarTodas, aoFechar = { confirmando = false })
    }
}

/** A confirmação do "Apagar todas": nada sai sem o "Apagar todas". */
@Composable
private fun ConfirmarApagarTodas(
    estado: VozDaPecaNaTela,
    aoApagar: () -> Unit,
    aoFechar: () -> Unit,
) {
    DialogoXadrezBruxo(
        titulo = stringResource(R.string.voz_apagar_todas_titulo, estado.nome),
        texto = stringResource(R.string.voz_apagar_todas_texto, estado.gravadas),
        aoFechar = aoFechar,
    ) {
        BotaoXadrezBruxo(stringResource(R.string.voz_apagar_todas_sim), {
            aoFechar()
            aoApagar()
        }, Modifier.fillMaxWidth())
        BotaoXadrezBruxo(stringResource(R.string.voz_apagar_todas_nao), aoFechar, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Cabecalho(estado: VozDaPecaNaTela) {
    Text(
        stringResource(R.string.voz_titulo, estado.nome),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineLarge,
    )
    Text(stringResource(R.string.voz_explicacao), style = MaterialTheme.typography.bodyMedium)
    Text(
        stringResource(R.string.voz_progresso, estado.gravadas, estado.total),
        style = MaterialTheme.typography.titleMedium,
        color = CoresXadrezBruxo.VerdeTexto,
    )
}

@Composable
private fun PermissaoNegada(aoAbrirAjustes: () -> Unit) {
    CartaoXadrezBruxo(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.voz_permissao_negada),
            color = CoresXadrezBruxo.VermelhoTexto,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        BotaoXadrezBruxo(stringResource(R.string.voz_abrir_ajustes), aoAbrirAjustes, Modifier.fillMaxWidth())
    }
}

/** As falas de uma situação, com o título dela. */
@Composable
private fun Grupo(
    grupo: GrupoDeFalas,
    estado: VozDaPecaNaTela,
    acoes: AcoesDaVoz,
) {
    Text(
        stringResource(tituloDa(grupo.situacao)),
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
    grupo.falas.forEach { fala ->
        val emGravacao = estado.emGravacao == fala.id
        CartaoDaFala(fala, if (emGravacao) estado.gravacao else null, estado.naoSalvou && emGravacao, acoes)
    }
}

/**
 * Uma fala: o texto e os botões do momento. Sem gravação em andamento: ouvir a original, gravar (ou
 * gravar de novo), e, se gravada, ouvir a minha e apagar. Gravando: parar. Com o rascunho: ouvir,
 * salvar, regravar e cancelar.
 *
 * @param gravacao o estado da gravação, só na fala que está sendo gravada.
 */
@Composable
private fun CartaoDaFala(
    fala: FalaNaTela,
    gravacao: EstadoDaGravacao?,
    naoSalvou: Boolean,
    acoes: AcoesDaVoz,
) {
    CartaoXadrezBruxo(Modifier.fillMaxWidth().testTag(tagDaFala(fala.id))) {
        Text(
            fala.texto,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (fala.gravada) {
            Text(
                stringResource(R.string.voz_gravada),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodySmall,
                color = CoresXadrezBruxo.VerdeTexto,
            )
        }
        AvisoDaGravacao(gravacao, naoSalvou)
        BotoesDaFala(fala, gravacao, acoes)
    }
}

/** Os botões do momento da fala. */
@Composable
private fun BotoesDaFala(
    fala: FalaNaTela,
    gravacao: EstadoDaGravacao?,
    acoes: AcoesDaVoz,
) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
        verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2),
    ) {
        when (gravacao) {
            is EstadoDaGravacao.Gravando -> {
                Botao(R.string.voz_parar, fala.texto, acoes.parar, destaque = true)
            }

            is EstadoDaGravacao.Rascunho -> {
                Botao(R.string.voz_ouvir_gravacao, fala.texto, acoes.ouvirRascunho)
                Botao(R.string.voz_salvar, fala.texto, acoes.salvar, destaque = true)
                Botao(R.string.voz_regravar, fala.texto, acoes.regravar)
                Botao(R.string.voz_cancelar, fala.texto, acoes.descartar)
            }

            else -> {
                Botao(R.string.voz_ouvir_original, fala.texto, { acoes.ouvirOriginal(fala.id) })
                Botao(
                    if (fala.gravada) R.string.voz_gravar_de_novo else R.string.voz_gravar,
                    fala.texto,
                    { acoes.gravar(fala.id) },
                )
                if (fala.gravada) {
                    Botao(R.string.voz_ouvir_minha, fala.texto, { acoes.ouvirMinha(fala.id) })
                    Botao(R.string.voz_apagar, fala.texto, { acoes.apagar(fala.id) })
                }
            }
        }
    }
}

/** O tempo da gravação, ou o aviso do que deu errado; o leitor de tela anuncia a mudança. */
@Composable
private fun AvisoDaGravacao(
    gravacao: EstadoDaGravacao?,
    naoSalvou: Boolean,
) {
    val aviso =
        when {
            naoSalvou -> {
                stringResource(R.string.voz_nao_salvou)
            }

            gravacao is EstadoDaGravacao.Gravando -> {
                stringResource(
                    R.string.voz_gravando,
                    gravacao.decorridoMs / MS_POR_SEGUNDO,
                    gravacao.limiteMs / MS_POR_SEGUNDO,
                )
            }

            gravacao is EstadoDaGravacao.Muda -> {
                stringResource(R.string.voz_muda)
            }

            gravacao is EstadoDaGravacao.SemMicrofone -> {
                stringResource(R.string.voz_sem_microfone)
            }

            else -> {
                return
            }
        }
    val erro = naoSalvou || gravacao is EstadoDaGravacao.Muda || gravacao is EstadoDaGravacao.SemMicrofone
    Text(
        aviso,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = if (erro) CoresXadrezBruxo.VermelhoTexto else CoresXadrezBruxo.AzulCaneta,
    )
}

/**
 * Um botão da fala. Para o leitor de tela, o rótulo leva o texto da fala ("Gravar: Rogo a Vossa
 * Mercê…"): os botões se repetem em cada cartão, e o Accessibility Scanner aponta descrições iguais.
 */
@Composable
private fun Botao(
    texto: Int,
    fala: String,
    aoTocar: () -> Unit,
    destaque: Boolean = false,
) {
    val rotulo = stringResource(texto)
    val descricao = stringResource(R.string.voz_botao_da_fala, rotulo, fala)
    BotaoXadrezBruxo(rotulo, aoTocar, Modifier.semantics { contentDescription = descricao }, destaque = destaque)
}

/** O título de cada situação na lista de falas; o teste confere que nenhuma situação fica sem. */
internal val TITULOS: Map<SituacaoDaFala, Int> =
    mapOf(
        SituacaoDaFala.DICA to R.string.voz_situacao_dica,
        SituacaoDaFala.RECUSA to R.string.voz_situacao_recusa,
        SituacaoDaFala.RECLAMACAO to R.string.voz_situacao_reclamacao,
        SituacaoDaFala.CAPTURA_FEITA to R.string.voz_situacao_captura_feita,
        SituacaoDaFala.CAPTURADO to R.string.voz_situacao_capturado,
        SituacaoDaFala.ALERTA_AMEACA to R.string.voz_situacao_alerta_ameaca,
        SituacaoDaFala.TATICA to R.string.voz_situacao_tatica,
        SituacaoDaFala.XEQUE to R.string.voz_situacao_xeque,
        SituacaoDaFala.PROMOCAO to R.string.voz_situacao_promocao,
        SituacaoDaFala.SUBIU_NIVEL to R.string.voz_situacao_subiu_nivel,
        SituacaoDaFala.VITORIA to R.string.voz_situacao_vitoria,
        SituacaoDaFala.DERROTA to R.string.voz_situacao_derrota,
        SituacaoDaFala.EMPATE to R.string.voz_situacao_empate,
        SituacaoDaFala.LANCE to R.string.voz_situacao_lance,
    )

private fun tituloDa(situacao: SituacaoDaFala): Int = TITULOS.getValue(situacao)

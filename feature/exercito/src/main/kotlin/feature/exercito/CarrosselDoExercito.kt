package io.github.alessandrosmarques.xadrezbruxo.feature.exercito

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Identificador do carrossel, para os testes. */
const val TAG_CARROSSEL = "carrossel-do-exercito"

/** Identificador de cada peça do carrossel: `peca-` + a casa de origem ("peca-cavalo-g1"). */
fun tagDaPecaNoCarrossel(codigo: String): String = "peca-$codigo"

/** O retrato da peça escolhida, no centro; as vizinhas encolhem até [ESCALA_MINIMA]. */
private val RetratoCentral = 120.dp
private val EspacoDaPagina = 156.dp
private val AlturaDoCarrossel = 168.dp
private const val ESCALA_MINIMA = 0.55f
private const val OPACIDADE_MINIMA = 0.35f

/** No carrossel o retrato é grande: a peça aparece mais inteira que na ficha pequena (wireframe). */
private const val PROPORCAO_NO_CARROSSEL = 1.3f

/** Mais longe que isso (em páginas), a vizinha já está no tamanho e na opacidade mínimos. */
private const val DISTANCIA_MAXIMA = 2f

/** Entre as setas cabe a peça do centro com o contorno e uma folga, em unidades de `espacoItem`. */
private const val FOLGAS_DAS_SETAS = 3

/** As setas têm área de toque de 48 dp (RNF-14). */
private val Seta = 48.dp
private val Ponto = 6.dp
private val PontoEscolhido = 10.dp

/**
 * O carrossel das peças do exército (proposta aprovada em 01/12/2026, `docs/visual/wireframe-exercito.jpg`):
 * a peça [escolhida] no centro, maior e com o contorno dourado, as vizinhas menores dos lados.
 * Deslizar, tocar numa vizinha ou nas setas muda a peça, e a ficha embaixo acompanha.
 */
@Composable
internal fun CarrosselDoExercito(
    fichas: List<FichaNaTela>,
    escolhida: Int,
    aoEscolher: (Int) -> Unit,
) {
    val estado = rememberPagerState(initialPage = escolhida) { fichas.size }
    val escopo = rememberCoroutineScope()
    // O carrossel manda na escolha: deslizar até uma peça a escolhe
    LaunchedEffect(estado.currentPage) { aoEscolher(estado.currentPage) }
    // E a escolha de fora (renomear, reiniciar) não tira o carrossel do lugar
    LaunchedEffect(escolhida) { if (estado.currentPage != escolhida) estado.animateScrollToPage(escolhida) }
    val irPara: (Int) -> Unit = { pagina -> escopo.launch { estado.animateScrollToPage(pagina) } }

    CartaoXadrezBruxo(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(AlturaDoCarrossel), contentAlignment = Alignment.Center) {
            val lateral = ((maxWidth - EspacoDaPagina) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = estado,
                modifier = Modifier.fillMaxWidth().testTag(TAG_CARROSSEL),
                contentPadding = PaddingValues(horizontal = lateral),
                pageSize = PageSize.Fixed(EspacoDaPagina),
                verticalAlignment = Alignment.CenterVertically,
            ) { pagina ->
                val distancia =
                    abs((estado.currentPage - pagina) + estado.currentPageOffsetFraction).coerceAtMost(DISTANCIA_MAXIMA)
                val fracao = distancia / DISTANCIA_MAXIMA
                PecaDoCarrossel(
                    ficha = fichas[pagina],
                    posicao = pagina + 1,
                    total = fichas.size,
                    noCentro = pagina == estado.currentPage,
                    modifier =
                        Modifier.graphicsLayer {
                            val escala = lerp(1f, ESCALA_MINIMA, fracao)
                            scaleX = escala
                            scaleY = escala
                            alpha = lerp(1f, OPACIDADE_MINIMA, fracao)
                        },
                    aoTocar = { irPara(pagina) },
                )
            }
            Setas(escolhida, fichas.lastIndex, irPara)
        }
        Pontos(fichas.size, escolhida)
    }
}

/** As setas ficam junto da peça do centro, entre ela e as vizinhas (wireframe aprovado). */
@Composable
private fun Setas(
    escolhida: Int,
    ultima: Int,
    irPara: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SetaDoCarrossel("‹", stringResource(R.string.exercito_peca_anterior), escolhida > 0) { irPara(escolhida - 1) }
        Spacer(Modifier.width(RetratoCentral + Medidas.espacoItem * FOLGAS_DAS_SETAS))
        SetaDoCarrossel(
            "›",
            stringResource(R.string.exercito_proxima_peca),
            escolhida < ultima,
        ) { irPara(escolhida + 1) }
    }
}

/** Uma peça do carrossel: o retrato com o rosto do humor e a skin; no centro, o contorno dourado. */
@Composable
private fun PecaDoCarrossel(
    ficha: FichaNaTela,
    posicao: Int,
    total: Int,
    noCentro: Boolean,
    modifier: Modifier,
    aoTocar: () -> Unit,
) {
    val descricao = stringResource(R.string.exercito_peca_no_carrossel, ficha.nome, ficha.id.codigo, posicao, total)
    Box(
        modifier
            .size(RetratoCentral + Medidas.espacoItem)
            .clip(CircleShape)
            .background(if (noCentro) CoresXadrezBruxo.OuroClaro else CoresXadrezBruxo.Papel, CircleShape)
            .border(Medidas.contorno * 2, if (noCentro) CoresXadrezBruxo.Ouro else CoresXadrezBruxo.Papel, CircleShape)
            .clickable(onClick = aoTocar)
            .testTag(tagDaPecaNoCarrossel(ficha.id.codigo))
            .clearAndSetSemantics {
                contentDescription = descricao
                role = Role.Button
                selected = noCentro
            },
        contentAlignment = Alignment.Center,
    ) {
        RetratoDaFicha(ficha.tipo, ficha.rosto, ficha.skin, RetratoCentral, PROPORCAO_NO_CARROSSEL)
    }
}

@Composable
private fun SetaDoCarrossel(
    simbolo: String,
    descricao: String,
    habilitada: Boolean,
    aoTocar: () -> Unit,
) {
    Box(
        Modifier
            .size(Seta)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(Medidas.contorno, MaterialTheme.colorScheme.outline, CircleShape)
            .graphicsLayer { alpha = if (habilitada) 1f else OPACIDADE_MINIMA }
            .clickable(enabled = habilitada, onClick = aoTocar)
            .semantics {
                contentDescription = descricao
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(simbolo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Os pontinhos de posição. Só enfeite: a posição já vai na descrição de cada peça. */
@Composable
private fun Pontos(
    total: Int,
    escolhida: Int,
) {
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Medidas.espacoItem / 2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { i ->
            Box(
                Modifier
                    .size(if (i == escolhida) PontoEscolhido else Ponto)
                    .background(
                        if (i == escolhida) MaterialTheme.colorScheme.onSurface else CoresXadrezBruxo.Neutro,
                        CircleShape,
                    ),
            )
        }
    }
}

/** A dica sob a ficha, que ensina o carrossel. */
@Composable
internal fun DicaDoCarrossel() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.exercito_dica_do_carrossel),
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
        )
    }
}

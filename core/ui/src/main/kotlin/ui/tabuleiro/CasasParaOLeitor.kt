package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import io.github.alessandrosmarques.xadrezbruxo.ui.R
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import kotlin.math.roundToInt

// Coordenadas são notação do xadrez, como a SAN: não são texto de interface a traduzir
private const val LETRAS = "abcdefgh"

/** Identificador de teste de cada casa para o leitor de tela: `casa-e4`. */
fun tagDaCasa(casa: CasaTabuleiro): String = "casa-${LETRAS[casa.coluna]}${casa.fileira + 1}"

/**
 * As 64 casas como itens do leitor de tela (passo 57, RNF-14): cada uma diz a coordenada, a peça
 * (com o nome do personagem, se tiver) e se está selecionada ou é destino, e tocar duas vezes nela
 * faz o mesmo que tocar na casa. Ficam por cima do desenho sem receber toques: o dedo continua
 * indo para o tabuleiro, que trata toque e arrasto.
 */
@Composable
internal fun BoxScope.CasasParaOLeitor(
    geometria: GeometriaTabuleiro,
    pecas: List<PecaNaCasa>,
    destaques: DestaquesTabuleiro,
    aoTocar: (CasaTabuleiro) -> Unit,
) {
    val lado = with(LocalDensity.current) { geometria.casa.toDp() }
    val porCasa = pecas.associateBy { CasaTabuleiro(it.coluna, it.fileira) }
    val acao = stringResource(R.string.tabuleiro_acao_tocar)
    for (fileira in 0 until CASAS) {
        for (coluna in 0 until CASAS) {
            val casa = CasaTabuleiro(coluna, fileira)
            val descricao = descricaoDaCasa(casa, porCasa[casa], destaques)
            val canto = geometria.cantoDaCasa(coluna, fileira)
            Box(
                Modifier
                    .offset { IntOffset(canto.x.roundToInt(), canto.y.roundToInt()) }
                    .size(lado)
                    .testTag(tagDaCasa(casa))
                    .semantics {
                        contentDescription = descricao
                        selected = destaques.selecionada == casa
                        onClick(acao) {
                            aoTocar(casa)
                            true
                        }
                    },
            )
        }
    }
}

/** "e4, Cabrito, peão branco, pode ir para cá", "d5, vazia". */
@Composable
private fun descricaoDaCasa(
    casa: CasaTabuleiro,
    peca: PecaNaCasa?,
    destaques: DestaquesTabuleiro,
): String {
    val coordenada = "${LETRAS[casa.coluna]}${casa.fileira + 1}"
    val conteudo =
        if (peca == null) {
            stringResource(R.string.tabuleiro_vazia)
        } else {
            val tipo = nomeDaPeca(peca.figura, peca.lado)
            // A peça se chama pelo tipo (passo 57): só um apelido do jogador vale ser lido antes,
            // senão o leitor diria "Peão, peão branco"
            val apelido = peca.nome?.takeUnless { tipo.startsWith(it, ignoreCase = true) }
            if (apelido == null) tipo else stringResource(R.string.tabuleiro_personagem, apelido, tipo)
        }
    val estado =
        when (casa) {
            destaques.selecionada -> stringResource(R.string.tabuleiro_selecionada)
            in destaques.capturas -> stringResource(R.string.tabuleiro_captura)
            in destaques.destinos -> stringResource(R.string.tabuleiro_destino)
            else -> null
        }
    return listOfNotNull(coordenada, conteudo, estado).joinToString(", ")
}

/** O nome de cada figura em cada cor; o gênero da figura decide a cor ("torre preta"). */
private val NOMES_DAS_PECAS: Map<Pair<FiguraPeca, LadoPeca>, Int> =
    mapOf(
        (FiguraPeca.PEAO to LadoPeca.BRANCO) to R.string.peca_peao_branco,
        (FiguraPeca.PEAO to LadoPeca.PRETO) to R.string.peca_peao_preto,
        (FiguraPeca.TORRE to LadoPeca.BRANCO) to R.string.peca_torre_branca,
        (FiguraPeca.TORRE to LadoPeca.PRETO) to R.string.peca_torre_preta,
        (FiguraPeca.BISPO to LadoPeca.BRANCO) to R.string.peca_bispo_branco,
        (FiguraPeca.BISPO to LadoPeca.PRETO) to R.string.peca_bispo_preto,
        (FiguraPeca.CAVALO to LadoPeca.BRANCO) to R.string.peca_cavalo_branco,
        (FiguraPeca.CAVALO to LadoPeca.PRETO) to R.string.peca_cavalo_preto,
        (FiguraPeca.DAMA to LadoPeca.BRANCO) to R.string.peca_dama_branca,
        (FiguraPeca.DAMA to LadoPeca.PRETO) to R.string.peca_dama_preta,
        (FiguraPeca.REI to LadoPeca.BRANCO) to R.string.peca_rei_branco,
        (FiguraPeca.REI to LadoPeca.PRETO) to R.string.peca_rei_preto,
    )

/** "peão branco", "torre preta", para o leitor de tela. */
@Composable
fun nomeDaPeca(
    figura: FiguraPeca,
    lado: LadoPeca,
): String = stringResource(NOMES_DAS_PECAS.getValue(figura to lado))

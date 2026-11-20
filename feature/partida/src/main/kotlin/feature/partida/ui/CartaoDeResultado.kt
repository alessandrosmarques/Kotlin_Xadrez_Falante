package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResumoNaTela
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Boca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.PecaXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Pose
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Sobrancelha
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Identificador do cartão de resultado para os testes. */
const val TAG_CARTAO_RESULTADO = "cartao-resultado"

/** Largura de cada rei no cartão. */
private val LarguraDoRei = 72.dp

/** Olhar para baixo do rei que perdeu (de -1 a 1). */
private const val OLHAR_CABISBAIXO = 0.7f

/** Rei que venceu: braços para cima e sorriso aberto. */
private val Vitoria = Expressao(sobrancelha = Sobrancelha.NEUTRO, boca = Boca.DENTES, pose = Pose.ACIMA)

/** Rei que perdeu: sobrancelha caída, boca triste, olhando para o chão. */
private val Derrota = Expressao(olharY = OLHAR_CABISBAIXO, sobrancelha = Sobrancelha.PREOCUPADO, boca = Boca.TRISTE)

/** Empate: os dois de mãos na cintura, sem graça. */
private val Empate = Expressao(sobrancelha = Sobrancelha.NEUTRO, boca = Boca.TORTO, pose = Pose.CINTURA)

/**
 * Resultado da partida (passo 26) no estilo do wireframe: os dois reis reagem ao fim (quem venceu
 * comemora, quem perdeu fica cabisbaixo, no empate os dois ficam sem graça), o título do tipo de
 * fim, o motivo, o placar do PGN e o número de lances. Abaixo, o resumo de cada exército com
 * personalidade (passo 44): fala de encerramento, moral, níveis e confiança e XP de cada peça.
 *
 * @param lances número de lances completos da partida (um de cada lado conta como um).
 * @param resumo um por exército com personalidade; vazio, o cartão fica só com o resultado.
 */
@Composable
fun CartaoDeResultado(
    resultado: ResultadoPartida,
    lances: Int,
    aoNovaPartida: () -> Unit,
    aoVerTabuleiro: () -> Unit,
    aoMenu: () -> Unit,
    modifier: Modifier = Modifier,
    resumo: List<ResumoNaTela> = emptyList(),
) {
    CartaoXadrezBruxo(
        modifier
            .fillMaxWidth()
            // Com fonte grande o resumo pode passar da altura da tela; os botões continuam alcançáveis
            .verticalScroll(rememberScrollState())
            .testTag(TAG_CARTAO_RESULTADO)
            // O leitor de tela anuncia o fim da partida assim que o cartão aparece
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Medidas.espacoBloco), verticalAlignment = Alignment.Bottom) {
            ReiDoResultado(Cor.BRANCA, resultado)
            ReiDoResultado(Cor.PRETA, resultado)
        }
        Text(
            text = tituloDo(resultado),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detalheDo(resultado),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Text(
            text =
                stringResource(
                    R.string.resultado_placar,
                    resultado.notacaoPgn,
                    pluralStringResource(R.plurals.resultado_lances, lances, lances),
                ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        resumo.forEach { ResumoDaPartidaTela(it, comCor = resumo.size > 1) }
        BotoesDoResultado(aoNovaPartida, aoVerTabuleiro, aoMenu)
    }
}

@Composable
private fun BotoesDoResultado(
    aoNovaPartida: () -> Unit,
    aoVerTabuleiro: () -> Unit,
    aoMenu: () -> Unit,
) {
    // Empilhados em largura total: "Ver tabuleiro" não cabe ao lado de outro botão em telas de 360 dp
    val largura = Modifier.fillMaxWidth()
    BotaoXadrezBruxo(stringResource(R.string.partida_nova), aoNovaPartida, largura, destaque = true)
    BotaoXadrezBruxo(stringResource(R.string.resultado_ver_tabuleiro), aoVerTabuleiro, largura)
    BotaoXadrezBruxo(stringResource(R.string.partida_voltar), aoMenu, largura)
}

@Composable
private fun ReiDoResultado(
    cor: Cor,
    resultado: ResultadoPartida,
) {
    val vencedor = vencedorDe(resultado)
    val expressao =
        when (vencedor) {
            null -> Empate
            cor -> Vitoria
            else -> Derrota
        }
    val lado = if (cor == Cor.BRANCA) LadoPeca.BRANCO else LadoPeca.PRETO
    // Decorativo: o título e o detalhe já dizem quem venceu
    PecaXadrezBruxo(FiguraPeca.REI, lado, Modifier.width(LarguraDoRei), expressao = expressao)
}

/** Quem venceu, ou `null` no empate. */
internal fun vencedorDe(resultado: ResultadoPartida): Cor? =
    when (resultado) {
        is ResultadoPartida.XequeMate -> resultado.vencedor
        is ResultadoPartida.Abandono -> resultado.vencedor
        is ResultadoPartida.TempoEsgotado -> resultado.vencedor
        is ResultadoPartida.Empate -> null
    }

@Composable
private fun tituloDo(resultado: ResultadoPartida): String =
    stringResource(
        when (resultado) {
            is ResultadoPartida.XequeMate -> R.string.resultado_titulo_mate
            is ResultadoPartida.Abandono -> R.string.resultado_titulo_abandono
            is ResultadoPartida.TempoEsgotado -> R.string.resultado_titulo_tempo
            is ResultadoPartida.Empate -> R.string.resultado_titulo_empate
        },
    )

@Composable
private fun detalheDo(resultado: ResultadoPartida): String =
    when (resultado) {
        is ResultadoPartida.XequeMate -> {
            stringResource(R.string.resultado_vitoria, lado(resultado.vencedor))
        }

        is ResultadoPartida.Abandono -> {
            stringResource(R.string.resultado_detalhe_abandono, cor(resultado.perdedor), lado(resultado.vencedor))
        }

        is ResultadoPartida.TempoEsgotado -> {
            stringResource(R.string.resultado_detalhe_tempo, cor(resultado.perdedor), lado(resultado.vencedor))
        }

        is ResultadoPartida.Empate -> {
            stringResource(detalheDoEmpate(resultado.motivo))
        }
    }

@Composable
private fun lado(cor: Cor): String =
    stringResource(if (cor == Cor.BRANCA) R.string.partida_lado_brancas else R.string.partida_lado_pretas)

@Composable
private fun cor(cor: Cor): String =
    stringResource(if (cor == Cor.BRANCA) R.string.resultado_cor_brancas else R.string.resultado_cor_pretas)

private fun detalheDoEmpate(motivo: MotivoEmpate): Int =
    when (motivo) {
        MotivoEmpate.AFOGAMENTO -> R.string.resultado_empate_afogamento
        MotivoEmpate.MATERIAL_INSUFICIENTE -> R.string.resultado_empate_material
        MotivoEmpate.SETENTA_E_CINCO_LANCES -> R.string.resultado_empate_75_lances
        MotivoEmpate.REPETICAO_QUINTUPLA -> R.string.resultado_empate_quintupla
        MotivoEmpate.CINQUENTA_LANCES -> R.string.resultado_empate_50_lances
        MotivoEmpate.REPETICAO_TRIPLA -> R.string.resultado_empate_tripla
        MotivoEmpate.ACORDO -> R.string.resultado_empate_acordo
        MotivoEmpate.TEMPO_SEM_MATERIAL -> R.string.resultado_empate_tempo
    }

@Preview(widthDp = 360)
@Composable
private fun PreviaCartaoDeResultado() {
    XadrezBruxoTheme {
        CartaoDeResultado(ResultadoPartida.XequeMate(Cor.PRETA), lances = 2, aoNovaPartida = {
        }, aoVerTabuleiro = {}, aoMenu = {})
    }
}

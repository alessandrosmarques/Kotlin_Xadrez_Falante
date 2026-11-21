package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResultadoDoGesto
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.SelecaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.FalaNoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.MovimentoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Tabuleiro

/**
 * Tabuleiro da partida com seleção e movimento (passo 21): tocar na origem e depois no destino,
 * ou arrastar. Mostra seleção, destinos, capturas e o último lance, vibra de leve ao mover e anima
 * o lance (passo 22): a peça desliza, a capturada cai e, no roque, a torre anda junto.
 *
 * A seleção é estado só da tela (some se a posição mudar); a posição e o histórico são de quem
 * chama, que recebe cada lance em [aoJogar].
 *
 * @param interativo `false` com a partida encerrada: o tabuleiro só mostra a posição.
 * @param animacoesReduzidas sem deslize, queda nem pulinho ("Reduzir animações", passo 55).
 * @param aoSelecionar avisa a peça selecionada (ou `null`, seleção solta) a cada troca: a peça
 *   tocada pode oferecer uma dica (passo 41) ou recusar (passo 42).
 * @param chaveDaSelecao quando muda, a seleção é solta (a peça tocada recusou o lance).
 * @param rostos o rosto de cada peça com personalidade (passo 43); as outras usam o do wireframe.
 * @param skins a skin de cada peça do exército do perfil (passo 56); as outras, a clássica.
 * @param tema as cores do tabuleiro (passo 56).
 */
@Composable
fun TabuleiroDaPartida(
    posicao: Posicao,
    aoJogar: (Lance) -> Unit,
    modifier: Modifier = Modifier,
    ultimoLance: Lance? = null,
    girado: Boolean = false,
    interativo: Boolean = true,
    animacoesReduzidas: Boolean = false,
    aoSelecionar: (Casa?) -> Unit = {},
    chaveDaSelecao: Int = 0,
    rostos: Map<Casa, ExpressaoBase> = emptyMap(),
    fala: FalaNoTabuleiro? = null,
    aoFecharFala: () -> Unit = {},
    skins: Map<Casa, SkinDaPeca> = emptyMap(),
    tema: TemaDoTabuleiro = TemaDoTabuleiro.PAPEL,
) {
    var selecao by remember(posicao, interativo, chaveDaSelecao) { mutableStateOf(SelecaoDeLance()) }
    // Fica fora do remember(posicao): o lance muda a posição, e a animação precisa sobreviver a isso
    var movimento by remember { mutableStateOf<MovimentoTabuleiro?>(null) }
    val vibracao = LocalHapticFeedback.current
    val pecas = remember(posicao, rostos, girado, skins) { pecasDaPosicao(posicao, rostos, girado, skins) }

    fun mudar(nova: SelecaoDeLance) {
        if (nova.origem != selecao.origem) aoSelecionar(nova.origem)
        selecao = nova
    }

    fun aplicar(
        resultado: ResultadoDoGesto,
        porArrasto: Boolean,
    ) {
        mudar(resultado.selecao)
        resultado.lance?.let { lance ->
            movimento = movimentoDe(posicao, lance, porArrasto, numero = (movimento?.numero ?: 0) + 1, skins)
            // Resposta imediata ao toque (doc 15 §13); vibração não exige permissão
            vibracao.performHapticFeedback(HapticFeedbackType.Confirm)
            aoJogar(lance)
        }
    }

    Tabuleiro(
        pecas = pecas,
        modifier = modifier,
        girado = girado,
        destaques = destaquesDe(selecao, ultimoLance),
        aoTocar = { casa -> if (interativo) aplicar(selecao.tocar(posicao, casa.paraCasa()), porArrasto = false) },
        aoPegar = { casa -> if (interativo) mudar(selecao.pegar(posicao, casa.paraCasa())) },
        aoSoltar = { _, destino -> if (interativo) aplicar(selecao.soltar(destino?.paraCasa()), porArrasto = true) },
        movimento = movimento,
        animacoesReduzidas = animacoesReduzidas,
        promocao = promocaoDe(selecao, posicao),
        // Depois da escolha o peão sai da casa de origem: desliza mesmo se chegou arrastado
        aoEscolherPromocao = { figura -> aplicar(selecao.escolherPromocao(figura.paraTipo()), porArrasto = false) },
        fala = fala,
        aoFecharFala = aoFecharFala,
        tema = tema.paraDesenho(),
    )
}

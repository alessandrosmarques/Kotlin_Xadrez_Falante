package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.SelecaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Deslocamento
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.DestaquesTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.MovimentoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.PecaNaCasa
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.PromocaoPendente

/*
 * Ponte entre as regras (`:core:regras`, via `:core:dominio`) e o desenho (`:core:ui`), que não
 * se conhecem (doc 04). As duas usam coluna e fileira de 0 a 7 a partir de a1.
 */

/** Casa do desenho para a casa das regras. */
internal fun CasaTabuleiro.paraCasa(): Casa = Casa.de(coluna, fileira)

/** Casa das regras para a casa do desenho. */
internal fun Casa.paraTabuleiro(): CasaTabuleiro = CasaTabuleiro(coluna, fileira)

/** Peças da [Posicao] para o tabuleiro desenhar, com a expressão padrão de cada figura. */
internal fun pecasDaPosicao(posicao: Posicao): List<PecaNaCasa> =
    posicao.pecas.map { (casa, peca) ->
        // TODO(passo-43): expressão pela confiança e pelo temperamento do personagem
        PecaNaCasa(
            casa.coluna,
            casa.fileira,
            figura(peca.tipo),
            if (peca.cor ==
                Cor.BRANCA
            ) {
                LadoPeca.BRANCO
            } else {
                LadoPeca.PRETO
            },
        )
    }

/** Destaques da seleção atual e do último lance. */
internal fun destaquesDe(
    selecao: SelecaoDeLance,
    ultimoLance: Lance?,
): DestaquesTabuleiro =
    DestaquesTabuleiro(
        selecionada = selecao.origem?.paraTabuleiro(),
        destinos = selecao.destinos.map { it.paraTabuleiro() }.toSet(),
        capturas = selecao.capturas.map { it.paraTabuleiro() }.toSet(),
        ultimoLance = ultimoLance?.let { listOf(it.origem.paraTabuleiro(), it.destino.paraTabuleiro()) }.orEmpty(),
    )

/**
 * O que animar depois do [lance] jogado em [antes] (passo 22): a peça que andou, a torre no
 * roque e a peça capturada (no en passant ela está ao lado, não no destino). Com [porArrasto] a
 * peça já está sob o dedo e não desliza de novo.
 */
internal fun movimentoDe(
    antes: Posicao,
    lance: Lance,
    porArrasto: Boolean,
    numero: Int,
): MovimentoTabuleiro {
    val principal = Deslocamento(lance.origem.paraTabuleiro(), lance.destino.paraTabuleiro(), deslizar = !porArrasto)
    val fileira = lance.origem.fileira
    // FIDE 3.8.2: no roque a torre passa para o outro lado do rei
    val torre =
        when (lance.especial) {
            LanceEspecial.ROQUE_CURTO -> {
                Deslocamento(
                    CasaTabuleiro(COLUNA_H, fileira),
                    CasaTabuleiro(COLUNA_F, fileira),
                )
            }

            LanceEspecial.ROQUE_LONGO -> {
                Deslocamento(
                    CasaTabuleiro(COLUNA_A, fileira),
                    CasaTabuleiro(COLUNA_D, fileira),
                )
            }

            else -> {
                null
            }
        }
    val casaCapturada =
        when {
            lance.especial == LanceEspecial.EN_PASSANT -> Casa.de(lance.destino.coluna, lance.origem.fileira)
            lance.captura -> lance.destino
            else -> null
        }
    val capturada = casaCapturada?.let { casa -> antes[casa]?.let { pecaNaCasa(casa, it) } }
    return MovimentoTabuleiro(listOfNotNull(principal, torre), capturada, numero)
}

private fun pecaNaCasa(
    casa: Casa,
    peca: Peca,
) = PecaNaCasa(
    casa.coluna,
    casa.fileira,
    figura(peca.tipo),
    if (peca.cor ==
        Cor.BRANCA
    ) {
        LadoPeca.BRANCO
    } else {
        LadoPeca.PRETO
    },
)

private const val COLUNA_A = 0
private const val COLUNA_D = 3
private const val COLUNA_F = 5
private const val COLUNA_H = 7

/** Balão de promoção aberto, se o peão selecionado chegou à última fileira (passo 23). */
internal fun promocaoDe(
    selecao: SelecaoDeLance,
    posicao: Posicao,
): PromocaoPendente? =
    selecao.promocaoPendente?.let { casa ->
        PromocaoPendente(casa.paraTabuleiro(), if (posicao.vez == Cor.BRANCA) LadoPeca.BRANCO else LadoPeca.PRETO)
    }

/** Tipo das regras para a figura do desenho (a escolha feita no balão de promoção). */
internal fun FiguraPeca.paraTipo(): TipoPeca =
    when (this) {
        FiguraPeca.PEAO -> TipoPeca.PEAO
        FiguraPeca.CAVALO -> TipoPeca.CAVALO
        FiguraPeca.BISPO -> TipoPeca.BISPO
        FiguraPeca.TORRE -> TipoPeca.TORRE
        FiguraPeca.DAMA -> TipoPeca.DAMA
        FiguraPeca.REI -> TipoPeca.REI
    }

private fun figura(tipo: TipoPeca): FiguraPeca =
    when (tipo) {
        TipoPeca.PEAO -> FiguraPeca.PEAO
        TipoPeca.CAVALO -> FiguraPeca.CAVALO
        TipoPeca.BISPO -> FiguraPeca.BISPO
        TipoPeca.TORRE -> FiguraPeca.TORRE
        TipoPeca.DAMA -> FiguraPeca.DAMA
        TipoPeca.REI -> FiguraPeca.REI
    }

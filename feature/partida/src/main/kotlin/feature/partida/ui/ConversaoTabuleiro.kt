package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.SelecaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.DestaquesTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.PecaNaCasa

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

private fun figura(tipo: TipoPeca): FiguraPeca =
    when (tipo) {
        TipoPeca.PEAO -> FiguraPeca.PEAO
        TipoPeca.CAVALO -> FiguraPeca.CAVALO
        TipoPeca.BISPO -> FiguraPeca.BISPO
        TipoPeca.TORRE -> FiguraPeca.TORRE
        TipoPeca.DAMA -> FiguraPeca.DAMA
        TipoPeca.REI -> FiguraPeca.REI
    }

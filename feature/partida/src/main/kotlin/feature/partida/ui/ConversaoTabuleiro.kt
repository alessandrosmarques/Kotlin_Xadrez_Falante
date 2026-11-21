package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.SelecaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Boca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Pose
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Sobrancelha
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.rostoPorCodigo
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Deslocamento
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.DestaquesTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.MovimentoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.PecaNaCasa
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.PromocaoPendente
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.TemaTabuleiro

/*
 * Ponte entre as regras (`:core:regras`, via `:core:dominio`) e o desenho (`:core:ui`), que não
 * se conhecem (doc 04). As duas usam coluna e fileira de 0 a 7 a partir de a1.
 */

/** Casa do desenho para a casa das regras. */
internal fun CasaTabuleiro.paraCasa(): Casa = Casa.de(coluna, fileira)

/** Casa das regras para a casa do desenho. */
internal fun Casa.paraTabuleiro(): CasaTabuleiro = CasaTabuleiro(coluna, fileira)

/**
 * Peças da [Posicao] para o tabuleiro desenhar. Quem tem personalidade usa o rosto dela
 * ([rostos], passo 43); as outras peças (as do computador) ficam com a expressão do wireframe.
 *
 * @param girado as pretas estão embaixo: o "olhar para a frente" de cada lado muda de sentido.
 * @param skins a skin de cada peça vestida (passo 56); as outras ficam na clássica.
 */
internal fun pecasDaPosicao(
    posicao: Posicao,
    rostos: Map<Casa, ExpressaoBase> = emptyMap(),
    girado: Boolean = false,
    skins: Map<Casa, SkinDaPeca> = emptyMap(),
): List<PecaNaCasa> =
    posicao.pecas.map { (casa, peca) ->
        val lado = if (peca.cor == Cor.BRANCA) LadoPeca.BRANCO else LadoPeca.PRETO
        val figura = figura(peca.tipo)
        val embaixo = (peca.cor == Cor.BRANCA) != girado
        val expressao = rostos[casa]?.paraDesenho(embaixo) ?: Expressao.doWireframe(figura, lado)
        PecaNaCasa(casa.coluna, casa.fileira, figura, lado, expressao, skins.skinDa(casa))
    }

private fun Map<Casa, SkinDaPeca>.skinDa(casa: Casa): SkinPeca = (this[casa] ?: SkinDaPeca.CLASSICA).paraDesenho()

/** A skin gravada no desenho do `:core:ui` (os dois não se conhecem, doc 04). */
internal fun SkinDaPeca.paraDesenho(): SkinPeca =
    when (this) {
        SkinDaPeca.CLASSICA -> SkinPeca.CLASSICA
        SkinDaPeca.BRUXARIA -> SkinPeca.BRUXARIA
    }

/** O tema das configurações no desenho do `:core:ui`. */
internal fun TemaDoTabuleiro.paraDesenho(): TemaTabuleiro =
    when (this) {
        TemaDoTabuleiro.PAPEL -> TemaTabuleiro.PAPEL
        TemaDoTabuleiro.NOITE -> TemaTabuleiro.NOITE
    }

/**
 * O rosto do catálogo (códigos do doc 05 §1.1) no desenho do `:core:ui`. Os códigos são os nomes
 * das constantes do desenho em minúsculas, conferidos pelo carregador dos catálogos; o olhar é a
 * intenção (centro, frente, inquieto), que vira direção conforme o lado da peça na tela.
 *
 * @param embaixo a peça está do lado de baixo da tela (para ela, a frente é para cima).
 */
internal fun ExpressaoBase.paraDesenho(embaixo: Boolean): Expressao =
    rostoPorCodigo(sobrancelha, boca, pose, olhar, palpebra, suor, embaixo)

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
 * peça já está sob o dedo e não desliza de novo. A capturada cai com a sua skin ([skins]).
 */
internal fun movimentoDe(
    antes: Posicao,
    lance: Lance,
    porArrasto: Boolean,
    numero: Int,
    skins: Map<Casa, SkinDaPeca> = emptyMap(),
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
    val capturada =
        casaCapturada?.let { casa ->
            antes[casa]?.let { pecaNaCasa(casa, it).copy(skin = skins.skinDa(casa)) }
        }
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

internal fun figura(tipo: TipoPeca): FiguraPeca =
    when (tipo) {
        TipoPeca.PEAO -> FiguraPeca.PEAO
        TipoPeca.CAVALO -> FiguraPeca.CAVALO
        TipoPeca.BISPO -> FiguraPeca.BISPO
        TipoPeca.TORRE -> FiguraPeca.TORRE
        TipoPeca.DAMA -> FiguraPeca.DAMA
        TipoPeca.REI -> FiguraPeca.REI
    }

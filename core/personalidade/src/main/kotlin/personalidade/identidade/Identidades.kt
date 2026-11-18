package io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao

/** Colunas da torre no roque (FIDE 3.8.2): de h para f no curto, de a para d no longo. */
private const val COLUNA_H = 7
private const val COLUNA_F = 5
private const val COLUNA_A = 0
private const val COLUNA_D = 3

/** Uma peça do tabuleiro com quem ela é: o personagem do exército da [cor] (doc 05 §1). */
data class PecaComIdentidade(
    val cor: Cor,
    val personagem: IdPersonagem,
)

/**
 * Quem é cada peça no tabuleiro, refeito do histórico como a posição (doc 04, RNF-12): desfazer é
 * recalcular, sem desfazer nada à mão. A identidade anda com a peça, sai na captura (inclusive en
 * passant), a torre a leva no roque, e o peão promovido continua o mesmo personagem (RF-29).
 */
object Identidades {
    /**
     * Quem está em cada casa na [posicao] de partida: cada peça que está na casa de origem do seu
     * tipo e cor. Numa posição montada (FEN de estudo), só essas peças ganham identidade.
     */
    fun naPosicao(posicao: Posicao): Map<Casa, PecaComIdentidade> =
        Cor.entries
            .flatMap { cor ->
                IdPersonagem.TODOS.mapNotNull { id ->
                    val casa = id.casaInicial(cor)
                    if (posicao[casa] == Peca(cor, id.tipo)) casa to PecaComIdentidade(cor, id) else null
                }
            }.toMap()

    /** Quem está em cada casa depois de jogar os [lances], em ordem, a partir de [inicial]. */
    fun aposLances(
        inicial: Posicao,
        lances: List<Lance>,
    ): Map<Casa, PecaComIdentidade> =
        lances.fold(naPosicao(inicial)) { identidades, lance -> aplicar(identidades, lance) }

    /** As identidades depois de um [lance] (já sabido legal: quem decide é o gerador de lances). */
    fun aplicar(
        identidades: Map<Casa, PecaComIdentidade>,
        lance: Lance,
    ): Map<Casa, PecaComIdentidade> {
        val novas = identidades.toMutableMap()
        // A peça capturada some antes de a outra chegar; no en passant ela está ao lado do destino
        val enPassant = lance.especial == LanceEspecial.EN_PASSANT
        if (enPassant) novas.remove(Casa.de(lance.destino.coluna, lance.origem.fileira))
        novas.remove(lance.destino)
        // A promoção não muda quem a peça é: só o tipo, que fica na posição
        novas.remove(lance.origem)?.let { novas[lance.destino] = it }
        moverTorreDoRoque(novas, lance)
        return novas
    }

    private fun moverTorreDoRoque(
        identidades: MutableMap<Casa, PecaComIdentidade>,
        lance: Lance,
    ) {
        val (de, para) =
            when (lance.especial) {
                LanceEspecial.ROQUE_CURTO -> COLUNA_H to COLUNA_F
                LanceEspecial.ROQUE_LONGO -> COLUNA_A to COLUNA_D
                else -> return
            }
        val fileira = lance.origem.fileira
        identidades.remove(Casa.de(de, fileira))?.let { identidades[Casa.de(para, fileira)] = it }
    }
}

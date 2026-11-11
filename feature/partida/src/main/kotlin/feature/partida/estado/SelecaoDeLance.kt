package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/**
 * Resultado de um gesto no tabuleiro: a nova seleção e, se o gesto completou um lance, o lance.
 */
data class ResultadoDoGesto(
    val selecao: SelecaoDeLance,
    val lance: Lance? = null,
)

/**
 * Seleção da peça e escolha do destino (passo 21). Imutável: cada gesto devolve outra seleção.
 *
 * - Tocar numa peça de quem joga seleciona e mostra os lances legais dela.
 * - Tocar num destino joga o lance.
 * - Tocar de novo na peça selecionada solta a seleção; tocar noutra peça própria troca a seleção.
 * - Qualquer outro toque não faz nada nem mostra erro (doc 15 §13: o jogador nunca é punido por
 *   um toque errado).
 *
 * Arrastar é pegar a peça na origem e soltar no destino; soltar fora de um destino devolve a peça
 * para a casa e mantém a seleção. A legalidade vem das regras ([GeradorLegal]): aqui só se escolhe.
 *
 * Promoção (passo 23): o peão que chega à última fileira deixa a promoção pendente em
 * [promocaoPendente], e o lance só sai quando o jogador escolhe a peça ([escolherPromocao]).
 * Tocar no tabuleiro enquanto o balão está aberto fecha o balão e mantém o peão selecionado.
 *
 * @property origem casa da peça selecionada, ou `null`.
 * @property lances lances legais da peça selecionada.
 * @property promocaoPendente casa de promoção esperando a escolha da peça, ou `null`.
 */
data class SelecaoDeLance(
    val origem: Casa? = null,
    val lances: List<Lance> = emptyList(),
    val promocaoPendente: Casa? = null,
) {
    /** Destinos sem captura, para as bolinhas. */
    val destinos: Set<Casa>
        get() = lances.filterNot { it.captura }.map { it.destino }.toSet()

    /** Destinos com captura, para o anel vermelho. */
    val capturas: Set<Casa>
        get() = lances.filter { it.captura }.map { it.destino }.toSet()

    /** Toque na [casa]. */
    fun tocar(
        posicao: Posicao,
        casa: Casa,
    ): ResultadoDoGesto =
        when {
            promocaoPendente != null -> ResultadoDoGesto(copy(promocaoPendente = null))
            lances.any { it.destino == casa } -> concluir(casa)
            casa == origem -> ResultadoDoGesto(SelecaoDeLance())
            ehDeQuemJoga(posicao, casa) -> ResultadoDoGesto(selecionar(posicao, casa))
            else -> ResultadoDoGesto(this)
        }

    /** Início de um arrasto sobre a [casa]: seleciona a peça sem alternar (pegar não solta). */
    fun pegar(
        posicao: Posicao,
        casa: Casa,
    ): SelecaoDeLance = if (ehDeQuemJoga(posicao, casa)) selecionar(posicao, casa) else this

    /** Fim de um arrasto na casa [destino] (`null` se o dedo saiu do tabuleiro). */
    fun soltar(destino: Casa?): ResultadoDoGesto =
        if (destino != null && lances.any { it.destino == destino }) concluir(destino) else ResultadoDoGesto(this)

    /**
     * Escolha da peça da promoção pendente. Sem promoção pendente, ou com um tipo que o peão não
     * pode virar, nada acontece.
     */
    fun escolherPromocao(tipo: TipoPeca): ResultadoDoGesto {
        val lance = lances.firstOrNull { it.destino == promocaoPendente && it.promocao == tipo }
        return if (lance != null) ResultadoDoGesto(SelecaoDeLance(), lance) else ResultadoDoGesto(this)
    }

    // Vários lances para o mesmo destino só acontecem na promoção (um por peça): aí o jogador escolhe
    private fun concluir(destino: Casa): ResultadoDoGesto {
        val candidatos = lances.filter { it.destino == destino }
        return if (candidatos.size > 1) {
            ResultadoDoGesto(copy(promocaoPendente = destino))
        } else {
            ResultadoDoGesto(SelecaoDeLance(), candidatos.single())
        }
    }

    private fun selecionar(
        posicao: Posicao,
        casa: Casa,
    ) = SelecaoDeLance(casa, GeradorLegal.lancesDa(posicao, casa))

    private fun ehDeQuemJoga(
        posicao: Posicao,
        casa: Casa,
    ) = posicao[casa]?.cor == posicao.vez
}

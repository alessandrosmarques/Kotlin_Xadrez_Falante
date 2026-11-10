package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LADO
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/** Tipos a que o peão promove, na ordem em que os lances são gerados (FIDE 3.7.5.1). */
private val PROMOCOES = listOf(TipoPeca.DAMA, TipoPeca.TORRE, TipoPeca.BISPO, TipoPeca.CAVALO)

/**
 * Gera os lances **pseudo-legais**: os que cada peça faz pelo seu movimento (FIDE 3.2 a 3.8),
 * sem conferir se o próprio rei fica em xeque, o que é papel do [GeradorLegal]. A exceção é o
 * roque, que já sai com todas as condições conferidas ([Roque]).
 *
 * A ordem dos lances é estável (doc 15 §9): casas de a1 a h8 e direções numa ordem fixa. O mesmo
 * lance sai sempre na mesma posição da lista, o que mantém dicas e falas determinísticas.
 */
object GeradorPseudoLegal {
    /** Lances pseudo-legais de todas as peças de quem joga ([Posicao.vez]). */
    fun lances(posicao: Posicao): List<Lance> =
        posicao.pecas
            .filter { (_, peca) -> peca.cor == posicao.vez }
            .flatMap { (casa, _) -> lancesDa(posicao, casa) }

    /**
     * Lances pseudo-legais da peça na [origem], seja de quem for a vez (serve também para saber
     * o que uma peça adversária ameaça). Casa vazia não tem lances.
     */
    fun lancesDa(
        posicao: Posicao,
        origem: Casa,
    ): List<Lance> {
        val peca = posicao[origem] ?: return emptyList()
        return when (peca.tipo) {
            TipoPeca.PEAO -> lancesDoPeao(posicao, origem, peca.cor)
            TipoPeca.CAVALO -> lancesDeSalto(posicao, origem, peca.cor, SALTOS_CAVALO)
            TipoPeca.BISPO -> lancesDeDeslize(posicao, origem, peca.cor, DIRECOES_DIAGONAIS)
            TipoPeca.TORRE -> lancesDeDeslize(posicao, origem, peca.cor, DIRECOES_RETAS)
            TipoPeca.DAMA -> lancesDeDeslize(posicao, origem, peca.cor, DIRECOES_TODAS)
            TipoPeca.REI -> lancesDeSalto(posicao, origem, peca.cor, DIRECOES_TODAS) + Roque.lances(posicao, origem)
        }
    }

    /** Cavalo e rei: uma casa em cada deslocamento, vazia ou com peça adversária. */
    private fun lancesDeSalto(
        posicao: Posicao,
        origem: Casa,
        cor: Cor,
        deslocamentos: List<Int>,
    ): List<Lance> =
        deslocamentos.mapNotNull { delta ->
            val destino = origem.deslocar(delta) ?: return@mapNotNull null
            val alvo = posicao[destino]
            when {
                alvo == null -> Lance(origem, destino)
                alvo.cor != cor -> Lance(origem, destino, captura = true)
                else -> null
            }
        }

    /** Bispo, torre e dama: andam em linha até a borda, uma peça própria ou uma captura. */
    private fun lancesDeDeslize(
        posicao: Posicao,
        origem: Casa,
        cor: Cor,
        direcoes: List<Int>,
    ): List<Lance> =
        buildList {
            for (delta in direcoes) {
                var destino = origem.deslocar(delta)
                while (destino != null) {
                    val alvo = posicao[destino]
                    if (alvo != null) {
                        if (alvo.cor != cor) add(Lance(origem, destino, captura = true))
                        break
                    }
                    add(Lance(origem, destino))
                    destino = destino.deslocar(delta)
                }
            }
        }

    /**
     * Peão: avança uma casa se estiver vazia, duas a partir da fileira inicial se as duas
     * estiverem vazias (FIDE 3.7.1–3.7.2), e captura na diagonal à frente (FIDE 3.7.3). Ao chegar
     * à última fileira, cada destino vira quatro lances, um por promoção.
     */
    private fun lancesDoPeao(
        posicao: Posicao,
        origem: Casa,
        cor: Cor,
    ): List<Lance> {
        val frente = if (cor == Cor.BRANCA) NORTE else SUL
        return avancosDoPeao(posicao, origem, cor, frente) + capturasDoPeao(posicao, origem, cor, frente)
    }

    private fun avancosDoPeao(
        posicao: Posicao,
        origem: Casa,
        cor: Cor,
        frente: Int,
    ): List<Lance> {
        val umaCasa = origem.deslocar(frente)
        if (umaCasa == null || posicao[umaCasa] != null) return emptyList()
        val fileiraInicial = if (cor == Cor.BRANCA) 1 else LADO - 2
        val duplo =
            umaCasa
                .deslocar(frente)
                ?.takeIf { origem.fileira == fileiraInicial && posicao[it] == null }
                ?.let { Lance(origem, it, especial = LanceEspecial.AVANCO_DUPLO) }
        return comPromocao(origem, umaCasa, captura = false) + listOfNotNull(duplo)
    }

    /**
     * Capturas na diagonal da frente, inclusive en passant (FIDE 3.7.3.1): a casa de en passant
     * está vazia, mas o peão de quem joga pode ir para ela capturando o peão que acabou de passar.
     * A casa só vale para quem tem a vez, por isso o peão adversário não ganha esse lance.
     */
    private fun capturasDoPeao(
        posicao: Posicao,
        origem: Casa,
        cor: Cor,
        frente: Int,
    ): List<Lance> =
        listOf(OESTE, LESTE)
            .mapNotNull { lado -> origem.deslocar(frente + lado) }
            .flatMap { destino ->
                when {
                    posicao[destino]?.cor == cor.oposta -> {
                        comPromocao(origem, destino, captura = true)
                    }

                    destino == posicao.enPassant && cor == posicao.vez -> {
                        listOf(Lance(origem, destino, captura = true, especial = LanceEspecial.EN_PASSANT))
                    }

                    else -> {
                        emptyList()
                    }
                }
            }

    /** O lance de peão, ou os quatro de promoção se o [destino] for a última fileira. */
    private fun comPromocao(
        origem: Casa,
        destino: Casa,
        captura: Boolean,
    ): List<Lance> =
        if (destino.fileira == 0 || destino.fileira == LADO - 1) {
            PROMOCOES.map { Lance(origem, destino, promocao = it, captura = captura) }
        } else {
            listOf(Lance(origem, destino, captura = captura))
        }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.taticas

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.DIRECOES_DIAGONAIS
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.DIRECOES_RETAS
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorPseudoLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlin.math.abs

/**
 * Valor clássico das peças em peões, usado só para decidir se um alvo "vale a pena" (o rei vale
 * mais que tudo). É uma convenção do xadrez, não um número de balanceamento do jogo: não muda a
 * confiança nem o XP das peças, que ficam em `balanceamento.json`.
 */
internal fun valor(tipo: TipoPeca): Int =
    when (tipo) {
        TipoPeca.PEAO -> VALOR_PEAO
        TipoPeca.CAVALO, TipoPeca.BISPO -> VALOR_PECA_MENOR
        TipoPeca.TORRE -> VALOR_TORRE
        TipoPeca.DAMA -> VALOR_DAMA
        TipoPeca.REI -> Int.MAX_VALUE
    }

private const val VALOR_PEAO = 1
private const val VALOR_PECA_MENOR = 3
private const val VALOR_TORRE = 5
private const val VALOR_DAMA = 9

/**
 * Encontra garfos, cravadas, peças penduradas, ameaças de mate em 1 e ataques descobertos a favor
 * de uma cor (passo 17). Para saber o que ameaça o próprio exército, pergunte pela cor adversária.
 *
 * As regras são simples de propósito: servem para dicas e falas, não para avaliar a posição (isso
 * é com o Stockfish). Um alvo "vale a pena" quando é o rei, quando vale mais que a peça que ataca,
 * ou quando está sem defesa.
 */
object DetectorDeTaticas {
    /** Todas as táticas a favor de [cor] na [posicao], em ordem estável (tipo, depois casa). */
    fun detectar(
        posicao: Posicao,
        cor: Cor,
    ): List<Tatica> =
        garfos(posicao, cor) +
            cravadas(posicao, cor) +
            pecasPenduradas(posicao, cor) +
            ameacasDeMate(posicao, cor) +
            ataquesDescobertos(posicao, cor)

    /** Peças de [cor] que atacam duas ou mais peças adversárias que valem a pena. */
    fun garfos(
        posicao: Posicao,
        cor: Cor,
    ): List<Tatica.Garfo> =
        pecasDe(posicao, cor).mapNotNull { (casa, peca) ->
            val alvos =
                GeradorPseudoLegal
                    .lancesDa(posicao, casa)
                    .filter { it.captura }
                    .map { it.destino }
                    .distinct()
                    .filter { alvo -> valeAPena(posicao, alvo, peca) }
            if (alvos.size >= 2) Tatica.Garfo(casa, alvos) else null
        }

    /** Peças adversárias presas por uma peça de longo alcance de [cor] na frente de outra mais valiosa. */
    fun cravadas(
        posicao: Posicao,
        cor: Cor,
    ): List<Tatica.Cravada> =
        linhasDeLongoAlcance(posicao, cor).mapNotNull { linha ->
            val cravada = posicao[linha.primeira]
            val protegida = posicao[linha.segunda]
            val ehCravada =
                cravada != null &&
                    protegida != null &&
                    cravada.cor == cor.oposta &&
                    protegida.cor == cor.oposta &&
                    valor(protegida.tipo) > valor(cravada.tipo)
            if (ehCravada) {
                Tatica.Cravada(linha.origem, linha.primeira, linha.segunda, absoluta = protegida.tipo == TipoPeca.REI)
            } else {
                null
            }
        }

    /** Peças adversárias (menos o rei) atacadas por [cor] e sem nenhuma defesa. */
    fun pecasPenduradas(
        posicao: Posicao,
        cor: Cor,
    ): List<Tatica.PecaPendurada> =
        pecasDe(posicao, cor.oposta)
            .filter { (casa, peca) ->
                peca.tipo != TipoPeca.REI &&
                    Ataques.atacada(posicao, casa, cor) &&
                    !Ataques.atacada(posicao, casa, cor.oposta)
            }.map { (casa, _) -> Tatica.PecaPendurada(casa) }

    /**
     * Lances de [cor] que dariam xeque-mate se fosse a vez dela. Quando a vez é do adversário, é
     * uma ameaça: ele precisa se defender. Se o adversário está em xeque agora, a pergunta não faz
     * sentido (seria capturar o rei) e a resposta é vazia.
     */
    fun ameacasDeMate(
        posicao: Posicao,
        cor: Cor,
    ): List<Tatica.AmeacaDeMate> {
        if (posicao.vez != cor && Ataques.emXeque(posicao)) return emptyList()
        val vezDeCor =
            if (posicao.vez == cor) {
                posicao
            } else {
                Posicao.criar(
                    posicao.pecas.toMap(),
                    cor,
                    posicao.roques,
                    null,
                    posicao.meiosLances,
                    posicao.numeroLance,
                )
            }
        return GeradorLegal
            .lances(vezDeCor)
            .filter { lance ->
                val depois = vezDeCor.aplicar(lance)
                Ataques.emXeque(depois) && GeradorLegal.lances(depois).isEmpty()
            }.map { Tatica.AmeacaDeMate(it) }
    }

    /** Peças de [cor] que, ao sair da linha, descobrem o ataque de outra peça de [cor] a um alvo valioso. */
    fun ataquesDescobertos(
        posicao: Posicao,
        cor: Cor,
    ): List<Tatica.AtaqueDescoberto> =
        linhasDeLongoAlcance(posicao, cor).mapNotNull { linha ->
            val escondida = posicao[linha.origem]
            val armado =
                escondida != null &&
                    posicao[linha.primeira]?.cor == cor &&
                    posicao[linha.segunda]?.cor == cor.oposta &&
                    podeSairDaLinha(posicao, linha.primeira, linha.delta) &&
                    valeAPena(posicao, linha.segunda, escondida)
            if (armado) Tatica.AtaqueDescoberto(linha.primeira, linha.origem, linha.segunda) else null
        }

    private fun pecasDe(
        posicao: Posicao,
        cor: Cor,
    ): List<Pair<Casa, Peca>> = posicao.pecas.filter { (_, peca) -> peca.cor == cor }

    /**
     * Para cada bispo, torre e dama de [cor] e cada direção em que anda: as duas primeiras peças
     * que aparecem na linha (de qualquer cor). É a base da cravada e do ataque descoberto.
     */
    private fun linhasDeLongoAlcance(
        posicao: Posicao,
        cor: Cor,
    ): List<Linha> =
        pecasDe(posicao, cor).flatMap { (casa, peca) ->
            direcoesDe(peca.tipo).mapNotNull { delta ->
                val pecas = duasPrimeiras(posicao, casa, delta)
                if (pecas.size == 2) Linha(casa, delta, pecas[0], pecas[1]) else null
            }
        }

    /** Peça de longo alcance em [origem], olhando na direção [delta]: [primeira] e [segunda] peças. */
    private data class Linha(
        val origem: Casa,
        val delta: Int,
        val primeira: Casa,
        val segunda: Casa,
    )

    private fun direcoesDe(tipo: TipoPeca): List<Int> =
        when (tipo) {
            TipoPeca.BISPO -> DIRECOES_DIAGONAIS
            TipoPeca.TORRE -> DIRECOES_RETAS
            TipoPeca.DAMA -> DIRECOES_RETAS + DIRECOES_DIAGONAIS
            else -> emptyList()
        }

    private fun duasPrimeiras(
        posicao: Posicao,
        origem: Casa,
        delta: Int,
    ): List<Casa> =
        generateSequence(origem.deslocar(delta)) { it.deslocar(delta) }
            .filter { posicao[it] != null }
            .take(2)
            .toList()

    /**
     * Se a peça da [frente] tem algum lance que sai da linha de direção [delta]; andar sobre a
     * própria linha não descobre nada. No 0x88 a diferença entre duas casas determina a direção:
     * o destino está na linha só se a diferença for um múltiplo de [delta] de até 7 passos.
     */
    private fun podeSairDaLinha(
        posicao: Posicao,
        frente: Casa,
        delta: Int,
    ): Boolean =
        GeradorPseudoLegal.lancesDa(posicao, frente).any { lance ->
            val desvio = lance.destino.indice - frente.indice
            desvio % delta != 0 || abs(desvio / delta) > LIMITE_DA_LINHA
        }

    private fun valeAPena(
        posicao: Posicao,
        alvo: Casa,
        atacante: Peca,
    ): Boolean {
        val peca = posicao[alvo] ?: return false
        return peca.tipo == TipoPeca.REI ||
            valor(peca.tipo) > valor(atacante.tipo) ||
            !Ataques.atacada(posicao, alvo, peca.cor)
    }

    private const val LIMITE_DA_LINHA = 7
}

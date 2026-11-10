package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

private const val COLUNAS = "abcdefgh"
private const val ROQUE_CURTO = "O-O"
private const val ROQUE_LONGO = "O-O-O"
private const val GRUPO_FILEIRA = 3
private const val GRUPO_DESTINO = 4
private const val GRUPO_PROMOCAO = 5

/**
 * Notação algébrica padrão (SAN): `e4`, `Cxf7+`, `exd6`, `O-O`, `e8=D#`.
 *
 * A escrita segue as regras do PGN: letra da peça (o peão não tem), desambiguação mínima (coluna,
 * senão fileira, senão as duas), `x` na captura, `=` na promoção e `+`/`#` no xeque e no mate.
 * A leitura é tolerante: aceita `0-0`, promoção sem `=`, `x` omitido, anotações (`!`, `?`) e
 * desambiguação a mais, desde que o lance seja único.
 */
object San {
    /** SAN do [lance], que precisa ser legal na [posicao]. */
    fun escrever(
        posicao: Posicao,
        lance: Lance,
        idioma: IdiomaNotacao = IdiomaNotacao.PORTUGUES,
    ): String {
        val peca = checkNotNull(posicao[lance.origem]) { "não há peça em ${lance.origem} para $lance" }
        val corpo =
            when {
                lance.especial == LanceEspecial.ROQUE_CURTO -> ROQUE_CURTO

                lance.especial == LanceEspecial.ROQUE_LONGO -> ROQUE_LONGO

                peca.tipo == TipoPeca.PEAO -> lanceDePeao(lance, idioma)

                else -> "${idioma.letra(
                    peca.tipo,
                )}${desambiguacao(posicao, lance)}${if (lance.captura) "x" else ""}${lance.destino}"
            }
        return corpo + sufixoDeXeque(posicao.aplicar(lance))
    }

    /** Lê [texto] como SAN na [posicao] e devolve o lance legal correspondente. */
    fun ler(
        posicao: Posicao,
        texto: String,
        idioma: IdiomaNotacao = IdiomaNotacao.PORTUGUES,
    ): Resultado<Lance, ErroSan> {
        val limpo =
            texto
                .trim()
                .removeSuffix("e.p.")
                .trim()
                .trimEnd('+', '#', '!', '?')
        val legais = GeradorLegal.lances(posicao)
        val candidatos =
            when (limpo.replace('0', 'O')) {
                ROQUE_CURTO -> legais.filter { it.especial == LanceEspecial.ROQUE_CURTO }
                ROQUE_LONGO -> legais.filter { it.especial == LanceEspecial.ROQUE_LONGO }
                else -> lancesQueBatem(posicao, legais, limpo, idioma) ?: return Resultado.Falha(ErroSan.Formato(texto))
            }
        return when (candidatos.size) {
            1 -> Resultado.Sucesso(candidatos.single())
            0 -> Resultado.Falha(ErroSan.Ilegal(texto))
            else -> Resultado.Falha(ErroSan.Ambiguo(texto, candidatos.map { it.uci }))
        }
    }

    private fun lanceDePeao(
        lance: Lance,
        idioma: IdiomaNotacao,
    ): String =
        buildString {
            if (lance.captura) append(COLUNAS[lance.origem.coluna]).append('x')
            append(lance.destino)
            lance.promocao?.let { append('=').append(idioma.letra(it)) }
        }

    /**
     * Coluna, fileira ou casa de origem, só quando outra peça igual também alcança o destino
     * (PGN 8.2.3.4): primeiro tenta a coluna, depois a fileira, por fim as duas.
     */
    private fun desambiguacao(
        posicao: Posicao,
        lance: Lance,
    ): String {
        val tipo = posicao[lance.origem]?.tipo
        val rivais =
            GeradorLegal
                .lances(posicao)
                .filter { it.destino == lance.destino && it.origem != lance.origem && posicao[it.origem]?.tipo == tipo }
                .map { it.origem }
        return when {
            rivais.isEmpty() -> ""
            rivais.none { it.coluna == lance.origem.coluna } -> COLUNAS[lance.origem.coluna].toString()
            rivais.none { it.fileira == lance.origem.fileira } -> (lance.origem.fileira + 1).toString()
            else -> lance.origem.nome
        }
    }

    private fun sufixoDeXeque(depois: Posicao): String =
        when {
            !Ataques.emXeque(depois) -> ""
            GeradorLegal.lances(depois).isEmpty() -> "#"
            else -> "+"
        }

    /** Lances legais que batem com o [texto], ou `null` se ele não tiver a forma de SAN. */
    private fun lancesQueBatem(
        posicao: Posicao,
        legais: List<Lance>,
        texto: String,
        idioma: IdiomaNotacao,
    ): List<Lance>? {
        val letras = idioma.todasAsLetras
        // Grupos: 1 peça, 2 coluna de origem, 3 fileira de origem, 4 destino, 5 promoção
        val grupos =
            Regex("^([$letras])?([a-h])?([1-8])?x?([a-h][1-8])(?:=?([$letras]))?$").find(texto)?.groupValues
                ?: return null
        val tipo = grupos[1].firstOrNull()?.let { idioma.tipo(it) } ?: TipoPeca.PEAO
        val coluna = grupos[2]
        val fileira = grupos[GRUPO_FILEIRA]
        val casaDestino = Casa.doNome(grupos[GRUPO_DESTINO])
        val promocao = grupos[GRUPO_PROMOCAO].firstOrNull()?.let { idioma.tipo(it) }
        return legais.filter { lance ->
            posicao[lance.origem]?.tipo == tipo &&
                lance.destino == casaDestino &&
                lance.promocao == promocao &&
                (coluna.isEmpty() || lance.origem.coluna == COLUNAS.indexOf(coluna[0])) &&
                (fileira.isEmpty() || lance.origem.fileira == fileira[0].digitToInt() - 1)
        }
    }
}

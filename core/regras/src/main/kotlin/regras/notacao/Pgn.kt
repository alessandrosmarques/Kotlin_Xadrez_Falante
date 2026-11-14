package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.ouSenao

/** Os sete cabeçalhos obrigatórios do PGN, na ordem exigida, com o valor padrão de cada um. */
private val SETE_CABECALHOS =
    listOf(
        "Event" to "?",
        "Site" to "?",
        "Date" to "????.??.??",
        "Round" to "?",
        "White" to "?",
        "Black" to "?",
        "Result" to "*",
    )

/** Largura máxima das linhas de lances: o padrão PGN pede no máximo 80 caracteres. */
private const val LARGURA_MAXIMA = 80

// "]" e "}" sempre escapados: o regex do Android (ICU) recusa a chave solta que a JVM aceita, e o
// app fechava ao exportar PGN no aparelho (passo 28) sem nenhum teste na JVM perceber
private val CABECALHO = Regex("""^\s*\[(\w+)\s+"((?:[^"\\]|\\.)*)"\]\s*$""")
private val COMENTARIO_ENTRE_CHAVES = Regex("""\{[^}]*\}""")
private val NUMERO_DO_LANCE = Regex("""^\d+\.+""")
private val NAG = Regex("""^\$\d+$""")
private val SO_ANOTACAO = Regex("""^[!?]+$""")
private val RESULTADOS = setOf("1-0", "0-1", "1/2-1/2", "*")

/**
 * Importação e exportação de partidas em PGN (Portable Game Notation), o formato que outros
 * programas de xadrez leem (RF-08). Os lances vão em SAN em inglês, como o padrão exige.
 *
 * A leitura ignora o que não muda a partida: comentários (`{...}` e `;` até o fim da linha),
 * variantes entre parênteses, NAGs (`$2`) e anotações (`!?`). Aceita o cabeçalho `FEN` para
 * partidas que não começam da posição inicial.
 */
object Pgn {
    /** Lê todas as partidas do [texto]; falha na primeira partida com erro, dizendo qual. */
    fun ler(texto: String): Resultado<List<PartidaPgn>, ErroPgn> {
        val blocos = dividirEmPartidas(texto)
        if (blocos.isEmpty()) return Resultado.Falha(ErroPgn.SemPartida)
        val partidas =
            blocos.mapIndexed {
                i,
                (cabecalhos, corpo),
                ->
                montar(i + 1, cabecalhos, corpo).ouSenao { return it }
            }
        return Resultado.Sucesso(partidas)
    }

    /** PGN da [partida]: os sete cabeçalhos obrigatórios, os demais, e os lances em linhas de até 80 colunas. */
    fun escrever(partida: PartidaPgn): String =
        buildString {
            for ((nome, valor) in cabecalhosParaEscrever(partida)) append("[$nome \"${escapar(valor)}\"]\n")
            append('\n')
            append(quebrarLinhas(textoDosLances(partida) + partida.resultado))
            append('\n')
        }

    /** Várias partidas no mesmo arquivo, separadas por uma linha em branco. */
    fun escrever(partidas: List<PartidaPgn>): String = partidas.joinToString("\n") { escrever(it) }

    private fun cabecalhosParaEscrever(partida: PartidaPgn): Map<String, String> {
        val cabecalhos = linkedMapOf<String, String>()
        for ((nome, padrao) in SETE_CABECALHOS) cabecalhos[nome] = partida.cabecalhos[nome] ?: padrao
        cabecalhos["Result"] = partida.resultado
        for ((nome, valor) in partida.cabecalhos) cabecalhos.putIfAbsent(nome, valor)
        cabecalhos.remove("SetUp")
        cabecalhos.remove("FEN")
        // PGN 9.7: partida fora da posição inicial leva SetUp "1" e o FEN de onde começou
        if (partida.inicial != Posicao.inicial()) {
            cabecalhos["SetUp"] = "1"
            cabecalhos["FEN"] = Fen.escrever(partida.inicial)
        }
        return cabecalhos
    }

    private fun textoDosLances(partida: PartidaPgn): String =
        buildString {
            var posicao = partida.inicial
            partida.lances.forEachIndexed { i, lance ->
                when {
                    posicao.vez == Cor.BRANCA -> append("${posicao.numeroLance}. ")

                    // Partida que começa com as pretas: "12... e5"
                    i == 0 -> append("${posicao.numeroLance}... ")
                }
                append(San.escrever(posicao, lance, IdiomaNotacao.INGLES)).append(' ')
                posicao = posicao.aplicar(lance)
            }
        }

    private fun quebrarLinhas(texto: String): String {
        val linhas = mutableListOf<StringBuilder>()
        for (palavra in texto.split(' ').filter { it.isNotEmpty() }) {
            val atual = linhas.lastOrNull()
            if (atual == null || atual.length + 1 + palavra.length > LARGURA_MAXIMA) {
                linhas += StringBuilder(palavra)
            } else {
                atual.append(' ').append(palavra)
            }
        }
        return linhas.joinToString("\n")
    }

    /** Separa o texto em pares (cabeçalhos, lances); um cabeçalho depois de lances abre outra partida. */
    private fun dividirEmPartidas(texto: String): List<Pair<Map<String, String>, String>> {
        val partidas = mutableListOf<Pair<Map<String, String>, String>>()
        var cabecalhos = linkedMapOf<String, String>()
        val corpo = StringBuilder()

        fun fechar() {
            if (cabecalhos.isNotEmpty() || corpo.isNotBlank()) partidas += cabecalhos to corpo.toString()
            cabecalhos = linkedMapOf()
            corpo.clear()
        }
        for (linha in texto.lines()) {
            // PGN 6: linha que começa com % é escape e é ignorada
            if (linha.startsWith('%')) continue
            val cabecalho = CABECALHO.find(linha)
            if (cabecalho != null) {
                if (corpo.isNotBlank()) fechar()
                cabecalhos[cabecalho.groupValues[1]] = desescapar(cabecalho.groupValues[2])
            } else {
                // O comentário com ; vai até o fim da linha, por isso sai antes de juntar as linhas
                corpo.append(linha.substringBefore(';')).append('\n')
            }
        }
        fechar()
        return partidas
    }

    private fun montar(
        numero: Int,
        cabecalhos: Map<String, String>,
        corpo: String,
    ): Resultado<PartidaPgn, ErroPgn> {
        val fen = cabecalhos["FEN"]
        val inicial =
            if (fen == null) {
                Posicao.inicial()
            } else {
                Fen.ler(fen).ouSenao { return Resultado.Falha(ErroPgn.FenInvalido(numero, it.erro)) }
            }
        val lances = mutableListOf<Lance>()
        var posicao = inicial
        for ((i, san) in fichasDeLance(corpo).withIndex()) {
            val lance =
                San.ler(posicao, san, IdiomaNotacao.INGLES).ouSenao {
                    return Resultado.Falha(ErroPgn.LanceInvalido(numero, i + 1, it.erro))
                }
            lances += lance
            posicao = posicao.aplicar(lance)
        }
        return Resultado.Sucesso(PartidaPgn(cabecalhos, inicial, lances))
    }

    /** Só os lances em SAN, sem comentários, variantes, números, NAGs, anotações soltas e resultado. */
    private fun fichasDeLance(corpo: String): List<String> =
        removerVariantes(COMENTARIO_ENTRE_CHAVES.replace(corpo, " "))
            .split(Regex("\\s+"))
            .map { NUMERO_DO_LANCE.replace(it, "") }
            .filter { it.isNotEmpty() && it !in RESULTADOS && !NAG.matches(it) && !SO_ANOTACAO.matches(it) }

    // Variantes podem se aninhar: "(10. Bg5+ Ke8 (10... Kc7) 11. Rd8#)"
    private fun removerVariantes(texto: String): String =
        buildString {
            var profundidade = 0
            for (caractere in texto) {
                when {
                    caractere == '(' -> profundidade++
                    caractere == ')' -> profundidade = maxOf(0, profundidade - 1)
                    profundidade == 0 -> append(caractere)
                }
            }
        }

    private fun escapar(valor: String) = valor.replace("\\", "\\\\").replace("\"", "\\\"")

    private fun desescapar(valor: String) = valor.replace("\\\"", "\"").replace("\\\\", "\\")
}

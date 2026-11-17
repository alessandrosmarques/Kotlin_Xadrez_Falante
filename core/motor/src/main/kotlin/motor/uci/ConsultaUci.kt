package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import kotlin.time.Duration

/** Lance em notação UCI: origem, destino e a peça da promoção. */
private val LANCE_UCI = Regex("[a-h][1-8][a-h][1-8][qrbn]?")

/**
 * Nome de opção UCI aceito: palavras de letras, números e `_`, separadas por um espaço (ex.:
 * `Skill Level`, `UCI_Elo`). Só espaços ou espaços repetidos o Stockfish recusaria, e o cache de
 * opções aplicadas da sessão ficaria diferente do motor (auditoria de 17/11/2026).
 */
private val NOME_DE_OPCAO = Regex("[A-Za-z0-9_]+( [A-Za-z0-9_]+)*")

/** Campos de um FEN completo: disposição, vez, roques, en passant e os dois contadores. */
private const val CAMPOS_DO_FEN = 6

/** Quando a busca termina sozinha. */
sealed interface LimiteBusca {
    /** `go movetime`: pensa [milissegundos] e responde. */
    data class TempoFixo(val milissegundos: Long) : LimiteBusca {
        init {
            require(milissegundos > 0) { "movetime precisa ser positivo: $milissegundos" }
        }
    }

    /** `go depth`: busca até [lances] de meio de profundidade. */
    data class Profundidade(val lances: Int) : LimiteBusca {
        init {
            require(lances > 0) { "profundidade precisa ser positiva: $lances" }
        }
    }

    /** `go infinite`: só termina pelo prazo da consulta ou por cancelamento. */
    data object Infinita : LimiteBusca
}

/**
 * O que perguntar ao motor: a posição, as opções UCI e até onde buscar (doc 07 §3 e §5).
 *
 * Tudo é validado aqui porque vira texto na entrada do processo: uma quebra de linha num campo
 * viraria um comando a mais.
 *
 * @property fen posição de partida.
 * @property lances lances em UCI jogados a partir de [fen] (`position fen … moves …`).
 * @property limite quando a busca termina sozinha.
 * @property prazo se não vier `bestmove` até lá, o cliente manda `stop` e devolve o melhor
 *   resultado parcial (orçamento da dica, doc 07 §5). Sem prazo, vale o `movetime` mais a folga
 *   ou o prazo padrão da [ConfiguracaoUci].
 * @property opcoes `setoption` aplicados antes da busca, em ordem. **As opções ficam valendo no
 *   processo** até mudarem: a consulta precisa trazer todas as de que depende (ex.: `MultiPV`,
 *   `UCI_LimitStrength`), senão herda as da consulta anterior.
 * @property lancesProcurados restringe a busca a estes lances (`searchmoves`), para avaliar o
 *   lance jogado no CPL.
 */
data class ConsultaUci(
    val fen: String,
    val lances: List<String> = emptyList(),
    val limite: LimiteBusca,
    val prazo: Duration? = null,
    val opcoes: Map<String, String> = emptyMap(),
    val lancesProcurados: List<String> = emptyList(),
) {
    init {
        // Seis campos e nada mais: um " moves …" escondido no FEN mudaria a posição no motor
        val campos = fen.split(' ')
        require(campos.size == CAMPOS_DO_FEN && campos.all { it.isNotEmpty() } && !temQuebraDeLinha(fen)) {
            "FEN inválido para UCI: '$fen'"
        }
        (lances + lancesProcurados).forEach { require(LANCE_UCI.matches(it)) { "lance UCI inválido: '$it'" } }
        opcoes.forEach { (nome, valor) ->
            // "value" no nome confundiria o setoption, que separa o nome do valor por essa palavra
            val nomeValido = NOME_DE_OPCAO.matches(nome) && "value" !in nome.lowercase().split(' ')
            require(nomeValido) { "opção UCI inválida: '$nome'" }
            require(!temQuebraDeLinha(valor)) { "valor inválido para '$nome': '$valor'" }
        }
        require(prazo == null || prazo.isPositive()) { "prazo precisa ser positivo: $prazo" }
    }

    /** O comando `position`. */
    internal fun comandoPosicao(): String =
        buildString {
            append("position fen ").append(fen)
            if (lances.isNotEmpty()) append(" moves ").append(lances.joinToString(" "))
        }

    /** O comando `go`; `searchmoves` fica por último porque consome o resto da linha. */
    internal fun comandoBusca(): String =
        buildString {
            append("go ")
            append(
                when (limite) {
                    is LimiteBusca.TempoFixo -> "movetime ${limite.milissegundos}"
                    is LimiteBusca.Profundidade -> "depth ${limite.lances}"
                    LimiteBusca.Infinita -> "infinite"
                },
            )
            if (lancesProcurados.isNotEmpty()) append(" searchmoves ").append(lancesProcurados.joinToString(" "))
        }

    private fun temQuebraDeLinha(texto: String): Boolean = texto.any { it == '\n' || it == '\r' }
}

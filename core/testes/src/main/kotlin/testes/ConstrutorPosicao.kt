package io.github.alessandrosmarques.xadrezbruxo.testes

private const val LADO_TABULEIRO = 8
private const val SIMBOLOS_PECAS = "KQRBNPkqrbnp"
private const val COLUNAS = "abcdefgh"
private const val SEM_VALOR = "-"

/** Fileira do alvo de en passant: 3ª depois de lance das brancas, 6ª depois das pretas. */
private const val FILEIRA_EN_PASSANT_BRANCAS = 3
private const val FILEIRA_EN_PASSANT_PRETAS = 6

/**
 * Monta uma posição peça a peça e devolve o FEN, para que o teste mostre a posição de forma
 * legível em vez de uma string FEN difícil de conferir.
 *
 * ```kotlin
 * // Mate do corredor: a torre branca em a8 dá xeque e o rei preto não tem fuga
 * val fen = posicao {
 *     peca('K', "g1"); peca('R', "a8")
 *     peca('k', "g8"); peca('p', "f7"); peca('p', "g7"); peca('p', "h7")
 *     vezDasBrancas = false
 * }
 * ```
 *
 * Só garante a estrutura do FEN (casas, símbolos, campos). Se a posição é legal fica para o
 * leitor de FEN de `:core:regras` (`Fen.ler`). A conversão fica lá, e não aqui, para que
 * `:core:testes` não dependa de `:core:regras`, que já depende dele nos testes.
 */
class ConstrutorPosicao internal constructor() {
    private val pecas = linkedMapOf<String, Char>()

    /** `true` se as brancas jogam. */
    var vezDasBrancas: Boolean = true

    /** Direitos de roque no formato FEN (`KQkq`, `Kq`, `-`). */
    var roques: String = SEM_VALOR
        set(valor) {
            require(valor == SEM_VALOR || (valor.isNotEmpty() && valor.all { it in "KQkq" })) {
                "roques inválidos: '$valor' (use combinação de KQkq ou '-')"
            }
            field = valor
        }

    /** Casa-alvo de en passant (`e3`, `d6`) ou `-`. */
    var enPassant: String = SEM_VALOR
        set(valor) {
            require(valor == SEM_VALOR || casaEnPassantValida(valor)) {
                "en passant inválido: '$valor' (casa da 3ª ou 6ª fileira, ou '-')"
            }
            field = valor
        }

    /** Meios-lances desde a última captura ou lance de peão (regra dos 50 lances). */
    var meiosLances: Int = 0
        set(valor) {
            require(valor >= 0) { "meios-lances não pode ser negativo: $valor" }
            field = valor
        }

    /** Número do lance completo, começando em 1. */
    var numeroLance: Int = 1
        set(valor) {
            require(valor >= 1) { "número do lance começa em 1: $valor" }
            field = valor
        }

    /**
     * Põe a peça de [simbolo] FEN (maiúscula = branca) na [casa] em notação algébrica (`e4`).
     * Falha se a casa já estiver ocupada, para pegar erro de digitação no teste.
     */
    fun peca(
        simbolo: Char,
        casa: String,
    ) {
        require(simbolo in SIMBOLOS_PECAS) { "símbolo de peça inválido: '$simbolo' (use $SIMBOLOS_PECAS)" }
        require(casaValida(casa)) { "casa inválida: '$casa' (de a1 a h8)" }
        val anterior = pecas.putIfAbsent(casa, simbolo)
        require(anterior == null) { "a casa $casa já tem '$anterior'" }
    }

    /** FEN completo, com os seis campos. */
    fun fen(): String {
        val campos =
            listOf(
                disposicao(),
                if (vezDasBrancas) "w" else "b",
                roques,
                enPassant,
                meiosLances.toString(),
                numeroLance.toString(),
            )
        return campos.joinToString(" ")
    }

    // FEN descreve da 8ª fileira para a 1ª; casas vazias seguidas viram um número
    private fun disposicao(): String =
        (LADO_TABULEIRO downTo 1).joinToString("/") { fileira ->
            buildString {
                var vazias = 0
                for (coluna in COLUNAS) {
                    val peca = pecas["$coluna$fileira"]
                    if (peca == null) {
                        vazias++
                    } else {
                        if (vazias > 0) append(vazias)
                        vazias = 0
                        append(peca)
                    }
                }
                if (vazias > 0) append(vazias)
            }
        }

    private fun casaValida(casa: String): Boolean =
        casa.length == 2 && casa[0] in COLUNAS && casa[1].digitToIntOrNull() in 1..LADO_TABULEIRO

    private fun casaEnPassantValida(casa: String): Boolean =
        casaValida(casa) &&
            casa[1].digitToInt().let { it == FILEIRA_EN_PASSANT_BRANCAS || it == FILEIRA_EN_PASSANT_PRETAS }
}

/** Monta uma posição com [ConstrutorPosicao] e devolve o FEN. */
fun posicao(bloco: ConstrutorPosicao.() -> Unit): String = ConstrutorPosicao().apply(bloco).fen()

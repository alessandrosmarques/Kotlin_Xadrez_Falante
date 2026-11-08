package io.github.alessandrosmarques.xadrezbruxo.regras

/**
 * Resultado de uma operação que pode falhar de um jeito esperado (FEN inválido, PGN malformado).
 * Erro esperado é resultado, não exceção (doc 15 §6); o tipo [E] diz exatamente o que deu errado.
 */
sealed interface Resultado<out T, out E> {
    /** Deu certo e produziu [valor]. */
    data class Sucesso<out T>(val valor: T) : Resultado<T, Nothing>

    /** Falhou com [erro]. */
    data class Falha<out E>(val erro: E) : Resultado<Nothing, E>

    /** O valor, ou `null` se falhou. */
    fun valorOuNull(): T? =
        when (this) {
            is Sucesso -> valor
            is Falha -> null
        }

    /** O erro, ou `null` se deu certo. */
    fun erroOuNull(): E? =
        when (this) {
            is Sucesso -> null
            is Falha -> erro
        }
}

/**
 * O valor, ou executa [saida] com a falha. Feito para encadear etapas sem aninhar `when`:
 * `val pecas = lerPecas(texto).ouSenao { return it }`.
 */
inline fun <T, E> Resultado<T, E>.ouSenao(saida: (Resultado.Falha<E>) -> Nothing): T =
    when (this) {
        is Resultado.Sucesso -> valor
        is Resultado.Falha -> saida(this)
    }

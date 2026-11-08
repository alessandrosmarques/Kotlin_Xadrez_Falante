package io.github.alessandrosmarques.xadrezbruxo.regras

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen

/** Casa pelo nome algébrico; falha o teste se o nome estiver errado. */
fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome)) { "casa inválida no teste: $nome" }

/** Posição de um FEN que o teste garante ser válido; falha mostrando o erro se não for. */
fun posicaoDe(fen: String): Posicao {
    val resultado = Fen.ler(fen)
    return requireNotNull(
        resultado.valorOuNull(),
    ) { "FEN de teste inválido: $fen → ${resultado.erroOuNull()?.mensagem}" }
}

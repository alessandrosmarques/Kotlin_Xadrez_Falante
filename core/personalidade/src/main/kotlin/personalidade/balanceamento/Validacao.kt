package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

/**
 * Confere uma regra do `balanceamento.json` na fronteira (doc 15 §5). A mensagem começa pelo
 * caminho do campo no arquivo (`confianca.recusa.base`), para quem edita saber onde mexer; o
 * carregador a devolve como erro tipado.
 */
internal fun exigir(
    condicao: Boolean,
    campo: String,
    detalhe: () -> String,
) {
    require(condicao) { "$campo: ${detalhe()}" }
}

/** Faixa de uma probabilidade ou proporção. */
internal val FRACAO = 0.0..1.0

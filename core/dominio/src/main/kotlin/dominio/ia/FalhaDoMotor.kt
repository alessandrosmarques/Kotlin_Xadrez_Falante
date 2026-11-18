package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

/**
 * Por que o motor não deu a resposta: o lance do adversário (passo 33) ou a avaliação de um lance
 * (CPL, passo 34). Contra a IA, a tela oferece tentar de novo; na análise, o lance fica sem CPL
 * (doc 15 §6: nada falha para o jogador sem explicação, e a partida continua).
 */
sealed interface FalhaDoMotor {
    /** O motor não existe neste aparelho (APK sem a ABI) ou não iniciou. */
    data object Indisponivel : FalhaDoMotor

    /** O motor caiu ou travou duas vezes seguidas na mesma consulta (RNF-11). */
    data object NaoRespondeu : FalhaDoMotor

    /** O motor respondeu algo que não serve: lance ilegal, nenhum lance ou nenhuma avaliação. */
    data object RespostaInvalida : FalhaDoMotor
}

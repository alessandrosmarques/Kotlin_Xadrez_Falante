package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

/** Por que a partida terminou empatada. */
enum class MotivoEmpate {
    /** Sem lance legal e sem xeque (FIDE 5.2.1). */
    AFOGAMENTO,

    /** Nenhum lado consegue dar mate (FIDE 5.2.2). */
    MATERIAL_INSUFICIENTE,

    /** 75 lances sem captura nem lance de peão (FIDE 9.6.2). */
    SETENTA_E_CINCO_LANCES,

    /** A mesma posição pela quinta vez (FIDE 9.6.1). */
    REPETICAO_QUINTUPLA,

    /** Pedido pelo jogador depois de 50 lances sem captura nem lance de peão (FIDE 9.3). */
    CINQUENTA_LANCES,

    /** Pedido pelo jogador na terceira repetição (FIDE 9.2). */
    REPETICAO_TRIPLA,

    /** Os dois jogadores combinaram o empate (FIDE 9.1, modo local). */
    ACORDO,

    /** O tempo acabou, mas o outro lado não tinha como dar mate (FIDE 6.9). */
    TEMPO_SEM_MATERIAL,
}

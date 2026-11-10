package io.github.alessandrosmarques.xadrezbruxo.testes

/**
 * Posições de referência em FEN, usadas em vários testes. As de perft vêm da wiki Chess
 * Programming (doc 09, casos obrigatórios); os totais de nós ficam nos testes de perft (passo 14).
 */
object PosicoesConhecidas {
    /** Posição inicial do xadrez. */
    const val INICIAL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    /** Kiwipete (perft 2): roques, en passant, promoções e cravadas ao mesmo tempo. */
    const val KIWIPETE = "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1"

    /** Perft 3: final de peões e torres com en passant que expõe o rei na horizontal. */
    const val PERFT_3 = "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1"

    /** Perft 4: rei branco já em xeque (bispo de b6), promoções com captura e roques. */
    const val PERFT_4 = "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1"

    /** Perft 5: peão branco em d7 que promove com e sem captura, e cavalo preto infiltrado em f2. */
    const val PERFT_5 = "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8"

    /** Perft 6: posição de meio-jogo simétrica, sem regras especiais. */
    const val PERFT_6 = "r4rk1/1pp1qppp/p1np1n2/2b1p1B1/2B1P1b1/P1NP1N2/1PP1QPPP/R4RK1 w - - 0 10"
}

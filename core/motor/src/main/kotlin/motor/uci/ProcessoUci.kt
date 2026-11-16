package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import java.io.IOException

/**
 * Um processo que fala UCI pela entrada e pela saída padrão (passo 31, doc 07 §3). No aparelho é
 * o Stockfish ([ProcessoDoSistema]); nos testes da JVM, um dublê que responde como ele.
 *
 * Os métodos bloqueiam a thread: o [ClienteUci] os chama no dispatcher de E/S.
 */
interface ProcessoUci {
    /**
     * Manda uma linha de comando, já com a quebra de linha e o `flush`.
     *
     * @throws IOException se o processo já terminou (a entrada foi fechada).
     */
    fun enviar(comando: String)

    /**
     * Espera a próxima linha da saída.
     *
     * @return a linha, ou `null` quando a saída acabou (o processo terminou).
     * @throws IOException se a leitura falhar porque o processo foi destruído.
     */
    fun lerLinha(): String?

    /** Pede `quit`, espera o processo sair por pouco tempo e o destrói se ele não sair. */
    fun encerrar()

    /** Mata o processo na hora, sem conversa: usado quando ele travou ou ficou fora de sincronia. */
    fun destruir()
}

/** Abre um [ProcessoUci] novo; o [ClienteUci] chama de novo quando precisa reiniciar o motor. */
fun interface FabricaProcessoUci {
    /**
     * Inicia o processo, ainda sem o aperto de mãos UCI.
     *
     * @throws IOException se o sistema não conseguir executar o binário.
     */
    fun abrir(): ProcessoUci
}

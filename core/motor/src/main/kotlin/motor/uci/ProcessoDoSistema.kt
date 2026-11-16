package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import java.io.IOException
import java.util.concurrent.TimeUnit

/** Quanto o processo tem para sair sozinho depois do `quit` antes de ser destruído. */
private const val ESPERA_DO_QUIT_MS = 1_000L

/**
 * [ProcessoUci] sobre um processo do sistema operacional (o Stockfish de `ExecutavelStockfish`).
 *
 * @param processo processo já iniciado, com a saída de erro junto da saída padrão.
 */
class ProcessoDoSistema(private val processo: Process) : ProcessoUci {
    private val entrada = processo.outputStream.bufferedWriter()
    private val saida = processo.inputStream.bufferedReader()

    override fun enviar(comando: String) {
        entrada.write(comando)
        entrada.write("\n")
        entrada.flush()
    }

    override fun lerLinha(): String? = saida.readLine()

    // Entrada fechada no quit não é erro: o processo já terminou e só falta garantir o fim
    @Suppress("SwallowedException")
    override fun encerrar() {
        try {
            enviar("quit")
        } catch (entradaFechada: IOException) {
            // Entrada fechada: o processo já terminou ou está terminando; não há com quem conversar
            processo.destroy()
        }
        if (!processo.waitFor(ESPERA_DO_QUIT_MS, TimeUnit.MILLISECONDS)) processo.destroy()
    }

    override fun destruir() {
        processo.destroy()
    }
}

package io.github.alessandrosmarques.xadrezbruxo.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.BufferedReader
import java.io.Writer
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Tempo máximo de espera por uma resposta do motor. */
private const val ESPERA_SEGUNDOS = 20L

/**
 * O Stockfish empacotado roda no aparelho (passo 30): o binário da ABI certa foi extraído para o
 * `nativeLibraryDir` e responde UCI. Roda à mão, com o emulador ligado (fora do CI):
 * `.\gradlew.bat :core:motor:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class ExecutavelStockfishTest {
    private val leitor = Executors.newSingleThreadExecutor()
    private lateinit var executavel: ExecutavelStockfish
    private lateinit var processo: Process
    private lateinit var entrada: Writer
    private lateinit var saida: BufferedReader

    @Before
    fun iniciar() {
        executavel = ExecutavelStockfish(InstrumentationRegistry.getInstrumentation().targetContext)
        processo = executavel.iniciar()
        entrada = processo.outputStream.bufferedWriter()
        saida = processo.inputStream.bufferedReader()
    }

    @After
    fun encerrar() {
        processo.destroy()
        leitor.shutdownNow()
    }

    @Test
    fun deve_estar_no_nativeLibraryDir_e_executavel() {
        assertTrue("binário ausente em ${executavel.arquivo}", executavel.disponivel)
    }

    @Test
    fun deve_responder_uciok_sem_rede_nnue() {
        mandar("uci")

        val linhas = esperarAte("uciok")

        assertTrue(linhas.any { it.startsWith("id name Stockfish 15.1") })
        // ADR-010: sem rede no aparelho, o padrão precisa ser a avaliação clássica
        assertTrue(linhas.any { it.startsWith("option name Use NNUE type check default false") })
    }

    @Test
    fun deve_jogar_um_lance_da_posicao_inicial() {
        mandar("uci")
        esperarAte("uciok")
        mandar("isready")
        esperarAte("readyok")

        mandar("position startpos")
        mandar("go depth 10")
        val melhor = esperarAte("bestmove").last()

        assertTrue("resposta: $melhor", Regex("""bestmove [a-h][1-8][a-h][1-8]\S*.*""").matches(melhor))
    }

    @Test
    fun deve_sair_com_quit() {
        mandar("quit")

        assertTrue(processo.waitFor(ESPERA_SEGUNDOS, TimeUnit.SECONDS))
        assertEquals(0, processo.exitValue())
    }

    private fun mandar(comando: String) {
        entrada.write("$comando\n")
        entrada.flush()
    }

    /** Lê linhas até uma começar com [prefixo]; falha se o motor demorar ou fechar a saída. */
    private fun esperarAte(prefixo: String): List<String> =
        leitor
            .submit<List<String>> {
                buildList {
                    while (true) {
                        val linha = checkNotNull(saida.readLine()) { "o motor fechou a saída antes de '$prefixo'" }
                        add(linha)
                        if (linha.startsWith(prefixo)) break
                    }
                }
            }.get(ESPERA_SEGUNDOS, TimeUnit.SECONDS)
}

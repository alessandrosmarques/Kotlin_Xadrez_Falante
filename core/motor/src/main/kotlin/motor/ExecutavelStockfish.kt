package io.github.alessandrosmarques.xadrezbruxo.motor

import android.content.Context
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.FabricaProcessoUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ProcessoDoSistema
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ProcessoUci
import java.io.File

/** Nome do Stockfish dentro do APK (`jniLibs/<abi>/`); o prefixo `lib` e o `.so` são exigidos. */
const val NOME_DO_BINARIO = "libstockfish.so"

/**
 * Onde está e como se inicia o Stockfish no aparelho (passo 30, doc 07, ADR-002 e ADR-010).
 *
 * O binário vem no APK como biblioteca e o Android o extrai, na instalação, para o
 * `nativeLibraryDir`: pasta só de leitura para o app e a única de onde ele pode executar código
 * (Android 10+ proíbe executar arquivos da área de dados). Por segurança, o motor **nunca** é
 * copiado para uma pasta gravável e executado de lá: outro código poderia trocá-lo.
 *
 * Aqui só se inicia o processo; a conversa UCI (fila, prazos, reinício) é do `ClienteUci`, que
 * recebe esta classe como fábrica e a chama de novo quando o motor cai.
 *
 * @property arquivo o executável no `nativeLibraryDir`.
 */
class ExecutavelStockfish(val arquivo: File) : FabricaProcessoUci {
    /** O Stockfish instalado com o app de [contexto]. */
    constructor(contexto: Context) : this(File(contexto.applicationInfo.nativeLibraryDir, NOME_DO_BINARIO))

    /** Se o binário foi extraído e pode ser executado (falso se o APK veio sem a ABI do aparelho). */
    val disponivel: Boolean
        get() = arquivo.isFile && arquivo.canExecute()

    /**
     * Inicia um processo do Stockfish, que espera comandos UCI na entrada padrão. Quem chama é
     * dono do processo e deve encerrá-lo (`quit` ou [Process.destroy]) ao sair da partida.
     *
     * @throws java.io.IOException se o sistema não conseguir executar o binário.
     */
    fun iniciar(): Process =
        ProcessBuilder(arquivo.path)
            // O Stockfish não escreve nada útil na saída de erro; junto, um só leitor basta
            .redirectErrorStream(true)
            .start()

    /** Inicia o processo já embrulhado para o `ClienteUci`. */
    override fun abrir(): ProcessoUci = ProcessoDoSistema(iniciar())
}

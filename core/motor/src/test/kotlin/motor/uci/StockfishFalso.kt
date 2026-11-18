package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.LinkedBlockingQueue

/** Marca de fim da saída na fila (a saída de um processo que terminou). */
private const val FIM = "\u0000fim"

/** Como o dublê reage ao `go`. */
enum class ReacaoAoGo {
    /** Manda as análises e o `bestmove` na hora. */
    RESPONDE,

    /** Manda as análises e só responde ao `stop` (como `go infinite`). */
    PENSA_ATE_O_STOP,

    /** Termina o processo, como um motor que caiu no meio da busca. */
    MORRE,

    /** Não responde a nada, nem ao `stop`, como um motor travado. */
    TRAVA,
}

/**
 * Dublê do Stockfish para os testes na JVM: responde ao UCI pela mesma interface do processo
 * real, com respostas fixas (ou as de [respostaAoGo], conforme o `go` recebido), e grava tudo o
 * que recebeu.
 */
class StockfishFalso(
    private val reacao: ReacaoAoGo = ReacaoAoGo.RESPONDE,
    private val analises: List<String> = listOf("info depth 1 seldepth 1 multipv 1 score cp 20 nodes 20 pv e2e4 e7e5"),
    private val bestmove: String = "bestmove e2e4 ponder e7e5",
    private val respostaAoGo: ((comando: String) -> List<String>)? = null,
) : ProcessoUci {
    private val saida = LinkedBlockingQueue<String>()

    /** Comandos recebidos, em ordem. */
    val recebidos: MutableList<String> = CopyOnWriteArrayList()

    @Volatile
    var vivo = true
        private set

    @Volatile
    private var pensando = false

    @Volatile
    private var travado = false

    override fun enviar(comando: String) {
        if (!vivo) throw IOException("Broken pipe")
        recebidos += comando
        if (travado) return
        when {
            comando == "uci" -> responder("id name Stockfish falso", "uciok")
            comando == "isready" -> responder("readyok")
            comando == "quit" -> morrer()
            comando == "stop" -> if (pensando) parar()
            comando.startsWith("go") -> reagirAoGo(comando)
        }
    }

    override fun lerLinha(): String? {
        val linha = saida.take()
        if (linha == FIM) {
            // Devolve a marca para a próxima leitura também ver o fim
            saida.put(FIM)
            return null
        }
        return linha
    }

    override fun encerrar() {
        if (vivo) enviar("quit")
    }

    override fun destruir() {
        morrer()
    }

    /** Termina o processo de fora, como um `kill`. */
    fun morrer() {
        vivo = false
        saida.put(FIM)
    }

    private fun reagirAoGo(comando: String) {
        when (reacao) {
            ReacaoAoGo.RESPONDE -> {
                responder(*(respostaAoGo?.invoke(comando) ?: (analises + bestmove)).toTypedArray())
            }

            ReacaoAoGo.PENSA_ATE_O_STOP -> {
                pensando = true
                responder(*analises.toTypedArray())
            }

            ReacaoAoGo.MORRE -> {
                morrer()
            }

            ReacaoAoGo.TRAVA -> {
                travado = true
            }
        }
    }

    private fun parar() {
        pensando = false
        responder(bestmove)
    }

    private fun responder(vararg linhas: String) {
        linhas.forEach { saida.put(it) }
    }
}

/**
 * Fábrica de dublês: o n-ésimo processo aberto reage ao `go` como a n-ésima reação da lista (o
 * último se repete). Com [falharAoAbrir], não abre nada, como um APK sem o binário.
 */
class FabricaFalsa(
    private vararg val reacoes: ReacaoAoGo = arrayOf(ReacaoAoGo.RESPONDE),
    private val falharAoAbrir: Boolean = false,
    private val criar: (ReacaoAoGo) -> StockfishFalso = { StockfishFalso(it) },
) : FabricaProcessoUci {
    /** Processos abertos, em ordem. */
    val abertos: MutableList<StockfishFalso> = CopyOnWriteArrayList()

    override fun abrir(): ProcessoUci {
        if (falharAoAbrir) throw IOException("error=2, No such file or directory")
        val reacao = reacoes[minOf(abertos.size, reacoes.lastIndex)]
        return criar(reacao).also { abertos += it }
    }
}

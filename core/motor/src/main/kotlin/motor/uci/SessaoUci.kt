package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** Falha de um processo do motor; o [ClienteUci] descarta a sessão e tenta de novo. */
internal class FalhaDaSessao(
    val erro: ErroMotor,
    causa: Throwable? = null,
) : Exception(erro.mensagem, causa)

/** Como terminou a espera por uma linha. */
private sealed interface Espera {
    /** Chegou a linha esperada. */
    data class Chegou(val linha: String) : Espera

    /** O prazo acabou antes. */
    data object PrazoEsgotado : Espera

    /** A saída do processo acabou: ele terminou. */
    data object Fechou : Espera
}

/**
 * Conversa com um processo do motor, do aperto de mãos ao `quit` (doc 07 §3). Não é segura entre
 * threads: o [ClienteUci] a usa sob o `Mutex`.
 *
 * Uma coroutine em [escopo] lê a saída do processo sem parar e a põe num canal; as esperas leem o
 * canal com prazo. Assim um motor travado vira prazo esgotado, e um motor morto, canal fechado.
 *
 * [integra] diz se a conversa está em sincronia (nenhuma resposta pendente). Toda operação a
 * desliga no início e a religa no fim; se for interrompida no meio (cancelamento, falha), a
 * sessão fica não íntegra e o cliente a troca por um processo novo.
 */
internal class SessaoUci(
    private val processo: ProcessoUci,
    escopo: CoroutineScope,
    private val configuracao: ConfiguracaoUci,
) {
    private val linhas = Channel<String>(Channel.UNLIMITED)
    private val leitura = escopo.launch { lerSaida() }
    private val opcoesAplicadas = mutableMapOf<String, String>()

    /** `true` quando não há resposta pendente e a sessão pode receber a próxima operação. */
    var integra = false
        private set

    /** `uci` → `uciok`, threads e hash, `isready` → `readyok` (doc 07 §3). */
    suspend fun apertarMaos() {
        enviar("uci")
        esperarOuFalhar("uciok")
        enviar("setoption name Threads value ${configuracao.threads}")
        enviar("setoption name Hash value ${configuracao.hashMb}")
        sincronizar()
    }

    /** `ucinewgame`: o motor esquece a partida anterior (tabela de transposição, histórico). */
    suspend fun novaPartida() {
        integra = false
        enviar("ucinewgame")
        sincronizar()
    }

    /**
     * Faz a [consulta] e espera o `bestmove`. Se o prazo acabar, manda `stop` e devolve o
     * resultado parcial. Se a coroutine for cancelada, manda `stop`, espera o `bestmove` (para
     * a sessão continuar em sincronia) e propaga o cancelamento.
     *
     * @throws FalhaDaSessao se o processo terminar ou não responder nem ao `stop`.
     */
    suspend fun buscar(
        consulta: ConsultaUci,
        aoInformar: (InfoUci) -> Unit,
    ): ResultadoBusca {
        integra = false
        aplicarOpcoes(consulta.opcoes)
        // Também descarta sobras e confirma que o motor está vivo antes de começar a pensar
        sincronizar()
        integra = false
        enviar(consulta.comandoPosicao())
        enviar(consulta.comandoBusca())
        val coleta = ColetaDeAnalise(aoInformar)
        val (bestmove, interrompida) =
            try {
                when (val espera = esperar("bestmove", prazoDa(consulta), coleta::ler)) {
                    is Espera.Chegou -> espera.linha to false
                    Espera.PrazoEsgotado -> pararEEsperar(coleta) to true
                    Espera.Fechou -> throw FalhaDaSessao(ErroMotor.Caiu)
                }
            } catch (cancelado: CancellationException) {
                // NonCancellable: sem isto, a própria espera do stop seria cancelada na hora.
                // Com o bestmove recebido, a sessão segue em sincronia e serve a próxima consulta
                val parou = withContext(NonCancellable) { tentarParar(coleta) }
                if (parou != null) integra = true
                throw cancelado
            }
        integra = true
        return coleta.resultado(bestmove, interrompida)
    }

    /** Pede `quit` e encerra o processo (fim normal). */
    fun encerrar() {
        integra = false
        processo.encerrar()
        leitura.cancel()
    }

    /** Mata o processo na hora (travado, morto ou fora de sincronia). */
    fun destruir() {
        integra = false
        processo.destruir()
        leitura.cancel()
    }

    private fun lerSaida() {
        try {
            while (true) {
                val linha = processo.lerLinha() ?: break
                linhas.trySend(linha)
            }
        } catch (fimDaSaida: IOException) {
            // O processo foi destruído no meio da leitura: para quem espera, é saída fechada
            linhas.close(fimDaSaida)
        } finally {
            linhas.close()
        }
    }

    private suspend fun aplicarOpcoes(opcoes: Map<String, String>) {
        opcoes.forEach { (nome, valor) ->
            if (opcoesAplicadas[nome] != valor) {
                enviar("setoption name $nome value $valor")
                opcoesAplicadas[nome] = valor
            }
        }
    }

    private suspend fun sincronizar() {
        enviar("isready")
        esperarOuFalhar("readyok")
        integra = true
    }

    private fun prazoDa(consulta: ConsultaUci): Duration =
        consulta.prazo
            ?: when (val limite = consulta.limite) {
                is LimiteBusca.TempoFixo -> limite.milissegundos.milliseconds + configuracao.folgaDoTempo
                is LimiteBusca.Profundidade, LimiteBusca.Infinita -> configuracao.prazoPadrao
            }

    /** Manda `stop` e espera o `bestmove`; o motor que não responde nem a isso está travado. */
    private suspend fun pararEEsperar(coleta: ColetaDeAnalise): String =
        tentarParar(coleta) ?: throw FalhaDaSessao(ErroMotor.NaoResponde)

    /** Como [pararEEsperar], mas devolve `null` em vez de falhar (usado no cancelamento). */
    private suspend fun tentarParar(coleta: ColetaDeAnalise): String? {
        // Processo morto: não há bestmove a esperar, e a sessão fica não íntegra
        if (!tentarEnviar("stop")) return null
        return (esperar("bestmove", configuracao.esperaDoStop, coleta::ler) as? Espera.Chegou)?.linha
    }

    private suspend fun esperarOuFalhar(prefixo: String) {
        when (esperar(prefixo, configuracao.esperaDaResposta)) {
            is Espera.Chegou -> Unit
            Espera.PrazoEsgotado -> throw FalhaDaSessao(ErroMotor.NaoResponde)
            Espera.Fechou -> throw FalhaDaSessao(ErroMotor.Caiu)
        }
    }

    /** Lê linhas até uma começar com [prefixo]; as outras vão para [aoLer]. */
    private suspend fun esperar(
        prefixo: String,
        prazo: Duration,
        aoLer: (String) -> Unit = {},
    ): Espera {
        val limite = TimeSource.Monotonic.markNow() + prazo
        while (true) {
            val restante = -limite.elapsedNow()
            val recebida =
                if (restante.isPositive()) withTimeoutOrNull(restante) { linhas.receiveCatching() } else null
            if (recebida == null) return Espera.PrazoEsgotado
            val linha = recebida.getOrNull() ?: return Espera.Fechou
            if (linha.startsWith(prefixo)) return Espera.Chegou(linha)
            aoLer(linha)
        }
    }

    private fun enviar(comando: String) {
        if (!tentarEnviar(comando)) throw FalhaDaSessao(ErroMotor.Caiu)
    }

    /**
     * Manda o comando; `false` se a entrada do processo já estava fechada (ele terminou). A
     * `IOException` não se perde: ela é a resposta "processo morto", que quem chama trata.
     */
    @Suppress("SwallowedException")
    private fun tentarEnviar(comando: String): Boolean =
        try {
            processo.enviar(comando)
            true
        } catch (entradaFechada: IOException) {
            // Entrada fechada é o sinal de processo morto; quem chama trata como queda
            false
        }
}

/** Junta as análises que chegam durante a busca: a última exata de cada `multipv`. */
private class ColetaDeAnalise(private val aoInformar: (InfoUci) -> Unit) {
    private val porLinha = sortedMapOf<Int, InfoUci>()

    fun ler(linha: String) {
        val info = InfoUci.ler(linha) ?: return
        porLinha[info.multipv] = info
        aoInformar(info)
    }

    /** Monta o resultado a partir de `bestmove <lance> [ponder <lance>]`. */
    fun resultado(
        bestmove: String,
        interrompida: Boolean,
    ): ResultadoBusca {
        val partes = bestmove.trim().split(' ').filter { it.isNotEmpty() }
        // "(none)": a posição não tem lance legal (mate ou afogamento)
        val melhor = partes.getOrNull(1)?.takeUnless { it == "(none)" }
        val ponder = partes.indexOf("ponder").takeIf { it >= 0 }?.let { partes.getOrNull(it + 1) }
        return ResultadoBusca(melhor, ponder, porLinha.values.toList(), interrompida)
    }
}

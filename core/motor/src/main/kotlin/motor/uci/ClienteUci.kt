package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/** Uma consulta que falhou por queda ou trava do motor é repetida uma vez (doc 07 §3, RNF-11). */
private const val TENTATIVAS = 2

/**
 * Cliente UCI do motor (passo 31, doc 07 §3): um único processo, uma consulta por vez.
 *
 * - **Fila:** toda operação passa por um `Mutex`; quem chega depois espera a vez, na ordem.
 * - **Prazos:** `uciok`, `readyok` e o `bestmove` têm prazo ([ConfiguracaoUci]). Na busca, o
 *   prazo vencido vira `stop` e resultado parcial; o motor que não responde nem ao `stop` é
 *   tratado como travado.
 * - **Cancelamento:** cancelar a coroutine de uma busca manda `stop` e espera o `bestmove`, para
 *   o processo seguir em sincronia e servir a próxima consulta sem reiniciar.
 * - **Supervisão:** se o processo morrer ou travar, ele é destruído, um novo é aberto e a
 *   operação é repetida uma vez; falhando de novo, volta [ErroMotor].
 *
 * O processo abre na primeira operação (ou em [iniciar]) e fica vivo até [encerrar].
 *
 * @param fabrica abre o processo do motor (no aparelho, `ExecutavelStockfish`).
 * @param dispatcherIo onde rodam a leitura da saída e as chamadas que bloqueiam.
 * @param configuracao threads, hash e prazos.
 */
class ClienteUci(
    private val fabrica: FabricaProcessoUci,
    private val dispatcherIo: CoroutineDispatcher,
    private val configuracao: ConfiguracaoUci = ConfiguracaoUci(),
) {
    private val escopo = CoroutineScope(SupervisorJob() + dispatcherIo)
    private val mutex = Mutex()
    private var sessao: SessaoUci? = null

    /** Abre o processo e faz o aperto de mãos agora, para a primeira consulta não esperar. */
    suspend fun iniciar(): Resultado<Unit, ErroMotor> = naFila { }

    /** Avisa o motor de que começou outra partida (`ucinewgame`). */
    suspend fun novaPartida(): Resultado<Unit, ErroMotor> = naFila { it.novaPartida() }

    /**
     * Faz a [consulta] e espera a resposta.
     *
     * @param aoInformar recebe cada análise exata assim que chega (para mostrar a melhor linha
     *   parcial); roda na thread de E/S e deve ser rápido.
     * @return o `bestmove` com as análises, ou [ErroMotor] depois da segunda tentativa.
     * @throws kotlinx.coroutines.CancellationException se a coroutine for cancelada; o motor já
     *   recebeu `stop` quando ela chega a quem chamou.
     */
    suspend fun buscar(
        consulta: ConsultaUci,
        aoInformar: (InfoUci) -> Unit = {},
    ): Resultado<ResultadoBusca, ErroMotor> = naFila { it.buscar(consulta, aoInformar) }

    /** Manda `quit` e encerra o processo. Uma operação depois disto abre um processo novo. */
    suspend fun encerrar() {
        mutex.withLock {
            // Encerrar faz parte da limpeza: precisa acontecer mesmo com quem chamou cancelado
            withContext(NonCancellable + dispatcherIo) {
                sessao?.encerrar()
                sessao = null
            }
        }
    }

    private suspend fun <T> naFila(operacao: suspend (SessaoUci) -> T): Resultado<T, ErroMotor> =
        mutex.withLock { withContext(dispatcherIo) { comNovaTentativa(operacao) } }

    private suspend fun <T> comNovaTentativa(operacao: suspend (SessaoUci) -> T): Resultado<T, ErroMotor> {
        var ultimoErro: ErroMotor = ErroMotor.Caiu
        repeat(TENTATIVAS) {
            try {
                return Resultado.Sucesso(operacao(sessaoPronta()))
            } catch (falha: FalhaDaSessao) {
                descartarSessao()
                ultimoErro = falha.erro
            }
        }
        return Resultado.Falha(ultimoErro)
    }

    /** A sessão atual, se íntegra; senão, um processo novo com o aperto de mãos feito. */
    private suspend fun sessaoPronta(): SessaoUci {
        sessao?.takeIf { it.integra }?.let { return it }
        // Fora de sincronia (operação cancelada no meio sem resposta ao stop): não dá para confiar
        descartarSessao()
        val processo =
            try {
                fabrica.abrir()
            } catch (semExecutar: IOException) {
                throw FalhaDaSessao(ErroMotor.NaoIniciou(semExecutar.message ?: semExecutar.toString()), semExecutar)
            }
        val nova = SessaoUci(processo, escopo, configuracao)
        sessao = nova
        nova.apertarMaos()
        return nova
    }

    private fun descartarSessao() {
        sessao?.destruir()
        sessao = null
    }
}

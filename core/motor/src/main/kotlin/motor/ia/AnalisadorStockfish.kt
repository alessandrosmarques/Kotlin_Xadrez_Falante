package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorDeLances
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AvaliacaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ConfiguracaoCpl
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ProfundidadeAdaptativa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConsultaUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.LimiteBusca
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ResultadoBusca
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Prazo de cada busca da análise. Na profundidade da [ProfundidadeAdaptativa] ela leva bem menos;
 * o prazo só segura um aparelho que de repente ficou lento (o resultado parcial ainda serve).
 */
private val PRAZO_DA_BUSCA = 2.seconds

/**
 * Avalia os lances do jogador com o Stockfish em força total (passo 34, doc 07 §5): uma busca na
 * posição antes do lance dá a avaliação do melhor lance; se o jogador não jogou o melhor, uma
 * segunda busca só com o lance jogado (`searchmoves`) dá a avaliação dele. As duas avaliações são
 * do ponto de vista de quem jogou, porque o UCI avalia pelo lado que tem a vez.
 *
 * O [cliente] é um processo só da análise (ADR-011), para nunca atrasar o lance do adversário. A
 * profundidade se ajusta ao aparelho pela duração de cada análise ([ProfundidadeAdaptativa]).
 *
 * @param escopo onde [liberar] encerra o processo; vive enquanto o app vive.
 */
class AnalisadorStockfish(
    private val cliente: ClienteUci,
    configuracao: ConfiguracaoCpl,
    private val escopo: CoroutineScope,
) : AnalisadorDeLances {
    private val profundidade = ProfundidadeAdaptativa(configuracao)

    // A profundidade adaptativa não é segura entre threads: uma análise por vez
    private val vez = Mutex()

    override suspend fun avaliar(
        antes: EstadoPartida,
        lance: Lance,
    ): Resultado<AvaliacaoDeLance, FalhaDoMotor> =
        vez.withLock {
            val nivel = profundidade.atual
            val inicio = TimeSource.Monotonic.markNow()
            val consulta =
                ConsultaUci(
                    fen = Fen.escrever(antes.inicial),
                    lances = antes.lances.map { it.uci },
                    limite = LimiteBusca.Profundidade(nivel),
                    prazo = PRAZO_DA_BUSCA,
                    opcoes = opcoesDeForca(ForcaIa.Total),
                )
            val busca = cliente.buscar(consulta).ouFalha { return@withLock it }
            val melhor = busca.avaliacao() ?: return@withLock Resultado.Falha(FalhaDoMotor.RespostaInvalida)
            val jogado =
                if (busca.melhorLance == lance.uci) {
                    melhor
                } else {
                    val soOJogado =
                        cliente
                            .buscar(
                                consulta.copy(lancesProcurados = listOf(lance.uci)),
                            ).ouFalha { return@withLock it }
                    soOJogado.avaliacao() ?: return@withLock Resultado.Falha(FalhaDoMotor.RespostaInvalida)
                }
            val duracao = inicio.elapsedNow().inWholeMilliseconds
            profundidade.registrar(duracao)
            Resultado.Sucesso(AvaliacaoDeLance(melhor, jogado, busca.melhorLance, nivel, duracao))
        }

    override fun liberar() {
        escopo.launch { cliente.encerrar() }
    }

    private fun ResultadoBusca.avaliacao(): Int? = linhas.firstOrNull()?.avaliacao?.emCentipeoes()
}

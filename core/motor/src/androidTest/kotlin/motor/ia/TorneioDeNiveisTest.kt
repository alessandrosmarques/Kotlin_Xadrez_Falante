package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.motor.ExecutavelStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Arbitro
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.FimDePartida
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.TimeSource

private const val ETIQUETA = "Torneio"

/** Aberturas de partida, cada uma jogada com as duas cores, para as partidas não se repetirem. */
private val ABERTURAS =
    listOf(
        listOf("e2e4", "e7e5"),
        listOf("d2d4", "d7d5"),
        listOf("e2e4", "c7c5"),
        listOf("c2c4", "e7e5"),
    )

/** Partidas ao mesmo tempo (Threads 1 cada); com 3, o emulador de 4 núcleos fechou no meio do torneio. */
private const val PARTIDAS_SIMULTANEAS = 2

/** Desistência: os dois motores veem pelo menos esta vantagem, nos últimos [LANCES_DA_DESISTENCIA]. */
private const val VANTAGEM_DA_DESISTENCIA = 700
private const val LANCES_DA_DESISTENCIA = 6

/** Limite da partida em meios-lances; aí decide a avaliação média dos últimos lances. */
private const val LIMITE_DE_MEIOS_LANCES = 200
private const val VANTAGEM_NO_LIMITE = 200

/** Como uma partida do torneio terminou, do ponto de vista das brancas: 1, ½ ou 0. */
private data class Desfecho(
    val pontosDasBrancas: Double,
    val motivo: String,
)

/** Uma partida e o resultado. */
private data class PartidaJogada(
    val brancas: NivelIa,
    val pretas: NivelIa,
    val abertura: List<String>,
    val desfecho: Desfecho,
    val meiosLances: Int,
)

/**
 * Mini-torneio entre os níveis vizinhos da IA (passo 32): cada par joga 8 partidas (4 aberturas,
 * com as duas cores), e o nível de cima precisa fazer mais da metade dos pontos. Desistência
 * quando os dois motores concordam numa vantagem grande; no limite de lances, decide a avaliação.
 *
 * Demora (cerca de 25 min no `Pixel_7`), por isso só roda com o argumento `torneio=true`:
 * ```
 * .\gradlew.bat :core:motor:connectedDebugAndroidTest `
 *   "-Pandroid.testInstrumentationRunnerArguments.class=io.github.alessandrosmarques.xadrezbruxo.motor.ia.TorneioDeNiveisTest" `
 *   "-Pandroid.testInstrumentationRunnerArguments.torneio=true"
 * ```
 * Com `-Pandroid.testInstrumentationRunnerArguments.pares=1-2-3` joga só os pares que começam
 * nesses níveis (1 = Aprendiz × Iniciado). Em 16/11/2026 o emulador desligou duas vezes depois de
 * 16 a 20 min de torneio, então dá para rodar em partes.
 * O placar sai no logcat com a etiqueta `Torneio`, que o Gradle guarda em
 * `core/motor/build/outputs/androidTest-results/connected/`.
 */
@RunWith(AndroidJUnit4::class)
class TorneioDeNiveisTest {
    private val instrumentacao = InstrumentationRegistry.getInstrumentation()
    private val executavel = ExecutavelStockfish(instrumentacao.targetContext)
    private val niveis = (CarregadorDeBalanceamento.doRecurso() as Resultado.Sucesso).valor.niveisIa

    // Hash menor: são até 6 motores ao mesmo tempo; Threads 1 para as partidas não disputarem núcleos
    private val configuracao = ConfiguracaoUci(threads = 1, hashMb = 16)
    private val temposPorNivel = ConcurrentHashMap<String, MutableList<Long>>()

    @Test
    fun cadaNivelDeveVencerONivelDeBaixo() =
        runBlocking<Unit> {
            assumeTrue("só com -Pandroid.testInstrumentationRunnerArguments.torneio=true", pedido())
            val inicio = TimeSource.Monotonic.markNow()
            val vagas = Semaphore(PARTIDAS_SIMULTANEAS)
            val partidas =
                paresPedidos().flatMap { (fraco, forte) ->
                    ABERTURAS.flatMap { abertura ->
                        listOf(Triple(forte, fraco, abertura), Triple(fraco, forte, abertura))
                    }
                }
            val jogadas = CopyOnWriteArrayList<PartidaJogada>()

            partidas
                .map { (brancas, pretas, abertura) ->
                    async(Dispatchers.IO) {
                        vagas.withPermit {
                            jogar(brancas, pretas, abertura).also {
                                jogadas += it
                                registrar(it)
                            }
                        }
                    }
                }.awaitAll()

            val placares = paresPedidos().map { (fraco, forte) -> placar(fraco, forte, jogadas) }
            Log.i(ETIQUETA, "Torneio em ${inicio.elapsedNow().inWholeMinutes} min, ${jogadas.size} partidas")
            placares.forEach { Log.i(ETIQUETA, it.second) }
            niveis.filter { temposPorNivel.containsKey(it.id) }.forEach { nivel ->
                val tempos = temposPorNivel.getValue(nivel.id)
                Log.i(
                    ETIQUETA,
                    "${nivel.id}: ${tempos.size} lances, média ${tempos.average().toLong()} ms, máximo ${tempos.maxOrNull()} ms",
                )
            }
            val fracos = placares.filter { it.first <= 0.5 }.map { it.second }
            assertTrue("nível de cima sem maioria dos pontos: $fracos", fracos.isEmpty())
        }

    /** Os pares de níveis vizinhos a jogar: todos, ou os do argumento `pares` (ex.: `5-6`). */
    private fun paresPedidos(): List<Pair<NivelIa, NivelIa>> {
        val pedidos =
            InstrumentationRegistry
                .getArguments()
                .getString("pares")
                ?.split('-')
                ?.map { it.trim().toInt() }
        return niveis.zipWithNext().filter { (fraco, _) -> pedidos == null || fraco.numero in pedidos }
    }

    private fun pedido(): Boolean = InstrumentationRegistry.getArguments().getString("torneio") == "true"

    /** Pontos do nível de cima contra o de baixo (0 a 1) e a linha do placar. */
    private fun placar(
        fraco: NivelIa,
        forte: NivelIa,
        jogadas: List<PartidaJogada>,
    ): Pair<Double, String> {
        val doPar = jogadas.filter { setOf(it.brancas, it.pretas) == setOf(fraco, forte) }
        val pontos =
            doPar.sumOf {
                if (it.brancas ==
                    forte
                ) {
                    it.desfecho.pontosDasBrancas
                } else {
                    1 - it.desfecho.pontosDasBrancas
                }
            }
        val vitorias =
            doPar.count {
                (
                    if (it.brancas ==
                        forte
                    ) {
                        it.desfecho.pontosDasBrancas
                    } else {
                        1 - it.desfecho.pontosDasBrancas
                    }
                ) ==
                    1.0
            }
        val derrotas =
            doPar.count {
                (
                    if (it.brancas ==
                        forte
                    ) {
                        it.desfecho.pontosDasBrancas
                    } else {
                        1 - it.desfecho.pontosDasBrancas
                    }
                ) ==
                    0.0
            }
        val linha =
            "${forte.id} × ${fraco.id}: $pontos/${doPar.size} (+$vitorias =${doPar.size - vitorias - derrotas} -$derrotas)"
        return pontos / doPar.size to linha
    }

    private fun registrar(partida: PartidaJogada) {
        Log.i(
            ETIQUETA,
            "${partida.brancas.id} × ${partida.pretas.id} (${partida.abertura.joinToString(" ")}): " +
                "${partida.desfecho.pontosDasBrancas} em ${partida.meiosLances} meios-lances, ${partida.desfecho.motivo}",
        )
    }

    private suspend fun jogar(
        brancas: NivelIa,
        pretas: NivelIa,
        abertura: List<String>,
    ): PartidaJogada {
        val motores =
            mapOf(
                Cor.BRANCA to ClienteUci(executavel, Dispatchers.IO, configuracao),
                Cor.PRETA to ClienteUci(executavel, Dispatchers.IO, configuracao),
            )
        val nivelDa = mapOf(Cor.BRANCA to brancas, Cor.PRETA to pretas)
        val historico = mutableListOf(Posicao.inicial())
        val lances = mutableListOf<String>()
        val avaliacoes = mutableListOf<Int>()
        abertura.forEach { aplicar(it, historico, lances) }
        try {
            while (true) {
                desfechoPelasRegras(historico)?.let { return PartidaJogada(brancas, pretas, abertura, it, lances.size) }
                if (lances.size >= LIMITE_DE_MEIOS_LANCES) {
                    return PartidaJogada(brancas, pretas, abertura, desfechoNoLimite(avaliacoes), lances.size)
                }
                val vez = historico.last().vez
                val nivel = nivelDa.getValue(vez)
                val inicio = TimeSource.Monotonic.markNow()
                val resultado = motores.getValue(vez).buscar(consultaDoNivel(nivel, FEN_INICIAL, lances))
                temposPorNivel.getOrPut(nivel.id) { CopyOnWriteArrayList() } += inicio.elapsedNow().inWholeMilliseconds
                val busca = (resultado as? Resultado.Sucesso)?.valor ?: error("${nivel.id}: $resultado")
                val avaliacao =
                    busca.linhas
                        .firstOrNull()
                        ?.avaliacao
                        ?.emCentipeoes() ?: 0
                avaliacoes += if (vez == Cor.BRANCA) avaliacao else -avaliacao
                aplicar(requireNotNull(busca.melhorLance) { "sem lance numa posição não terminada" }, historico, lances)
                desistencia(avaliacoes)?.let { return PartidaJogada(brancas, pretas, abertura, it, lances.size) }
            }
        } finally {
            motores.values.forEach { it.encerrar() }
        }
    }

    private fun aplicar(
        uci: String,
        historico: MutableList<Posicao>,
        lances: MutableList<String>,
    ) {
        val atual = historico.last()
        val lance =
            GeradorLegal.lances(atual).find { it.uci == uci } ?: error("lance ilegal $uci em ${Fen.escrever(atual)}")
        historico += atual.aplicar(lance)
        lances += uci
    }

    /** Fim pelas regras; repetição tripla e 50 lances contam como empate pedido. */
    private fun desfechoPelasRegras(historico: List<Posicao>): Desfecho? {
        val situacao = Arbitro.avaliar(historico)
        return when (val fim = situacao.fim) {
            is FimDePartida.XequeMate -> Desfecho(if (fim.vencedor == Cor.BRANCA) 1.0 else 0.0, "mate")
            null -> situacao.reivindicacoes.firstOrNull()?.let { Desfecho(0.5, it.name.lowercase()) }
            else -> Desfecho(0.5, fim.toString())
        }
    }

    private fun desistencia(avaliacoes: List<Int>): Desfecho? {
        val ultimas = avaliacoes.takeLast(LANCES_DA_DESISTENCIA)
        if (ultimas.size < LANCES_DA_DESISTENCIA) return null
        return when {
            ultimas.all { it >= VANTAGEM_DA_DESISTENCIA } -> Desfecho(1.0, "pretas desistem")
            ultimas.all { it <= -VANTAGEM_DA_DESISTENCIA } -> Desfecho(0.0, "brancas desistem")
            else -> null
        }
    }

    private fun desfechoNoLimite(avaliacoes: List<Int>): Desfecho {
        val media = avaliacoes.takeLast(LANCES_DA_DESISTENCIA).average()
        return when {
            media >= VANTAGEM_NO_LIMITE -> Desfecho(1.0, "limite de lances, brancas melhores")
            media <= -VANTAGEM_NO_LIMITE -> Desfecho(0.0, "limite de lances, pretas melhores")
            else -> Desfecho(0.5, "limite de lances, igual")
        }
    }

    private companion object {
        const val FEN_INICIAL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    }
}

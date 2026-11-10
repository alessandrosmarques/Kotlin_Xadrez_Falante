package io.github.alessandrosmarques.xadrezbruxo.regras.desempenho

import io.github.alessandrosmarques.xadrezbruxo.regras.casa
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Arbitro
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Perft
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.DetectorDeTaticas
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.matchers.longs.shouldBeLessThan
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Rodadas de aquecimento: o JIT da JVM precisa compilar o código antes de medir. */
private const val RODADAS_AQUECIMENTO = 5

/** Rodadas medidas; o resultado é a mediana, que ignora uma rodada atrapalhada pelo GC. */
private const val RODADAS_MEDIDAS = 7

/** Meta do passo 18: lances legais em menos de 1 ms numa posição de meio-jogo. */
private const val META_NANOS = 1_000_000L

/**
 * Microbenchmark das operações mais usadas das regras (passo 18). Fica fora do `test` comum
 * (tag `desempenho`) porque tempo depende da máquina: num runner lento do CI viraria teste que
 * falha às vezes. Rode com `.\gradlew.bat :core:regras:desempenho` e registre os números no doc 09.
 *
 * É uma medição simples, sem JMH (que seria dependência nova): aquece o JIT, mede várias rodadas
 * e usa a mediana. Basta para conferir a meta de 1 ms, que está ordens de grandeza acima do medido.
 */
@Tag("desempenho")
class DesempenhoTest {
    /** Soma dos resultados, para o JIT não descartar o trabalho medido como código morto. */
    private var sumidouro = 0L

    /** Nanossegundos por operação (mediana das rodadas). */
    private fun medir(
        nome: String,
        operacoesPorRodada: Int,
        operacao: () -> Int,
    ): Long {
        repeat(RODADAS_AQUECIMENTO) { repeat(operacoesPorRodada) { sumidouro += operacao() } }
        val rodadas =
            List(RODADAS_MEDIDAS) {
                val inicio = System.nanoTime()
                repeat(operacoesPorRodada) { sumidouro += operacao() }
                (System.nanoTime() - inicio) / operacoesPorRodada
            }.sorted()
        val mediana = rodadas[rodadas.size / 2]
        println("DESEMPENHO | %-48s | %,10d ns/op | %8.4f ms/op".format(nome, mediana, mediana / 1e6))
        return mediana
    }

    private val meioJogo = posicaoDe(PosicoesConhecidas.KIWIPETE)
    private val meioJogoSemRoque = posicaoDe(PosicoesConhecidas.PERFT_6)

    @Test
    fun `lances legais da posicao inteira no meio-jogo`() {
        val kiwipete = medir("lances legais: Kiwipete (48 lances)", 20_000) { GeradorLegal.lances(meioJogo).size }
        val posicao6 =
            medir("lances legais: posição 6 da CPW (46 lances)", 20_000) { GeradorLegal.lances(meioJogoSemRoque).size }

        kiwipete shouldBeLessThan META_NANOS
        posicao6 shouldBeLessThan META_NANOS
    }

    @Test
    fun `lances legais de uma peca`() {
        // A dama de f3 da Kiwipete: a peça com mais lances, o pior caso de um toque na tela
        val tempo =
            medir("lances legais de uma peça: dama em f3", 50_000) { GeradorLegal.lancesDa(meioJogo, casa("f3")).size }

        tempo shouldBeLessThan META_NANOS
    }

    @Test
    fun `aplicar e desfazer um lance`() {
        val lances = GeradorLegal.lances(meioJogo)
        var i = 0
        medir("aplicar um lance", 200_000) { meioJogo.aplicar(lances[i++ % lances.size]).meiosLances }
        // Desfazer é voltar à posição anterior do histórico: a posição é imutável e fica guardada
        val historico = ArrayList<Posicao>(listOf(meioJogo))
        medir("aplicar + desfazer (guardar e tirar do histórico)", 200_000) {
            historico.add(meioJogo.aplicar(lances[i++ % lances.size]))
            historico.removeAt(historico.lastIndex).meiosLances
        }
    }

    @Test
    fun `operacoes que a tela usa a cada lance`() {
        medir(
            "árbitro (fim de partida) com 1 posição",
            5_000,
        ) { if (Arbitro.avaliar(listOf(meioJogo)).acabou) 1 else 0 }
        medir(
            "detector de táticas a favor das brancas",
            5_000,
        ) { DetectorDeTaticas.detectar(meioJogo, meioJogo.vez).size }
        val nos = 4_085_603L
        val inicio = System.nanoTime()
        Perft.contar(meioJogo, 4)
        val nanos = System.nanoTime() - inicio
        println(
            "DESEMPENHO | %-48s | %,10d nós/s".format(
                "perft 4 da Kiwipete (velocidade do gerador)",
                nos * 1_000_000_000L / nanos,
            ),
        )
    }
}

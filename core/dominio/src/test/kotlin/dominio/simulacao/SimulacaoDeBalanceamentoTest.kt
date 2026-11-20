package io.github.alessandrosmarques.xadrezbruxo.dominio.simulacao

import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.random.Random

/** Temperatura do adversário: a do jogador médio, que escolhe o nível da IA parecido com o dele. */
private const val TEMPERATURA_DO_ADVERSARIO = 100.0

/**
 * Simulação de balanceamento (passo 45). O relatório completo (centenas de partidas, alguns
 * minutos) só roda com a tarefa `simularBalanceamento`:
 * ```
 * .\gradlew.bat :core:dominio:simularBalanceamento
 * ```
 * Ele sai em `core/dominio/build/simulacao/relatorio-balanceamento.md`. Propriedades opcionais:
 * `-PsimulacaoCarreiras=4 -PsimulacaoPartidas=100`.
 */
class SimulacaoDeBalanceamentoTest {
    private val balanceamento = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).personalidade

    private fun simulacao(
        temperatura: Double,
        semente: Long,
    ): Simulacao {
        val aleatorio = Random(semente)
        return Simulacao(
            balanceamento,
            JogadorSimulado(temperatura, aleatorio),
            JogadorSimulado(TEMPERATURA_DO_ADVERSARIO, aleatorio),
            aleatorio,
        )
    }

    @Test
    fun `deve repetir a mesma partida com a mesma semente e respeitar o limite de recusas`() {
        val exercito = simulacao(100.0, 1L).carreira(1).single().resumo

        val (primeira, guardado) = simulacao(100.0, 7L).partida(exercitoRebelde(), Cor.BRANCA)
        val (segunda, _) = simulacao(100.0, 7L).partida(exercitoRebelde(), Cor.BRANCA)

        exercito.pecas.size shouldBe 16
        primeira shouldBe segunda
        // Exército rebelde: recusa, mas no máximo 1 a cada 3 lances do jogador (passo 39)
        primeira.recusas shouldBeGreaterThan 0
        (primeira.recusas <= (primeira.lancesDoJogador + 2) / 3) shouldBe true
        guardado.xp.valores.values
            .sum() shouldBeGreaterThan 0
    }

    @Test
    fun `relatorio de balanceamento`() {
        assumeTrue(System.getProperty("simulacao") == "true", "só com a tarefa simularBalanceamento")
        val carreiras = System.getProperty("simulacaoCarreiras")?.toIntOrNull() ?: 4
        val partidas = System.getProperty("simulacaoPartidas")?.toIntOrNull() ?: 100
        // Fraco erra muito, médio é o alvo do plano (1 a 3 recusas), forte erra pouco
        val perfis =
            listOf("Fraco" to 200.0, "Médio" to 100.0, "Forte" to 40.0).map { (nome, temperatura) ->
                PerfilSimulado(
                    nome,
                    temperatura,
                    List(
                        carreiras,
                    ) { c -> simulacao(temperatura, semente = 1000L * c + temperatura.toLong()).carreira(partidas) },
                )
            }

        val relatorio = RelatorioDeBalanceamento.markdown(perfis, TEMPERATURA_DO_ADVERSARIO)

        File("build/simulacao").mkdirs()
        File("build/simulacao/relatorio-balanceamento.md").writeText(relatorio)
        println(relatorio)
    }

    private fun exercitoRebelde() =
        ExercitoSalvo(ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 0 }), XpDoExercito.novo())
}

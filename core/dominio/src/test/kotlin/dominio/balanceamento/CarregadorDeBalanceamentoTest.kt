package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

/** Leitura e validação do `balanceamento.json` (passo 32: a escada da IA). */
class CarregadorDeBalanceamentoTest {
    @Test
    fun `deve carregar do classpath a escada decidida no passo 32`() {
        val balanceamento = CarregadorDeBalanceamento.doRecurso().valorOuNull()

        balanceamento?.niveisIa?.map { it.id } shouldBe
            listOf("aprendiz", "iniciado", "adepto", "feiticeiro", "mago", "grao-mago", "arquimago")
        balanceamento?.niveisIa?.map { it.forca } shouldBe
            listOf(
                ForcaIa.Habilidade(0),
                ForcaIa.EloLimitado(1500),
                ForcaIa.EloLimitado(1700),
                ForcaIa.EloLimitado(2000),
                ForcaIa.EloLimitado(2300),
                ForcaIa.EloLimitado(2600),
                ForcaIa.Total,
            )
        balanceamento?.niveisIa?.map { it.movetimeMs } shouldBe listOf(100L, 200, 400, 600, 800, 1200, 1800)
    }

    @Test
    fun `deve respeitar o RNF-04 nos tetos de tempo`() {
        val niveis =
            CarregadorDeBalanceamento
                .doRecurso()
                .valorOuNull()
                ?.niveisIa
                .orEmpty()

        // RNF-04: até 0,5 s nos níveis baixos (1 a 3) e 2 s no máximo
        niveis.filter { it.numero <= 3 }.all { it.tempoMaximoMs <= 500 } shouldBe true
        niveis.all { it.tempoMaximoMs <= 2_000 } shouldBe true
    }

    @Test
    fun `deve converter Elo em Skill Level como o Stockfish 15_1`() {
        // Valores da fórmula do search.cpp: Elo 1350 é praticamente o Skill Level 0
        ForcaIa.EloLimitado(1350).habilidadeEquivalente() shouldBe (0.0096 plusOrMinus 0.0001)
        ForcaIa.EloLimitado(1700).habilidadeEquivalente() shouldBe (3.06 plusOrMinus 0.01)
        // O Elo máximo ainda fica abaixo da força total (Skill Level 20)
        ForcaIa.EloLimitado(2850).habilidadeEquivalente() shouldBe (18.46 plusOrMinus 0.01)
    }

    @Test
    fun `deve recusar a escada original do doc 07 em que o Iniciado era mais forte que o Adepto`() {
        val texto =
            arquivo(
                nivel(1, "aprendiz", skill = 0, movetime = 100),
                nivel(2, "iniciado", skill = 3, movetime = 200),
                nivel(3, "adepto", elo = 1400, movetime = 400),
            )

        val erro = CarregadorDeBalanceamento.ler(texto).erroOuNull()

        erro.shouldBeInstanceOf<ErroBalanceamento.EscadaDaIaFora>()
        erro.mensagem shouldContain "nível 3 (adepto"
    }

    @Test
    fun `deve recusar nivel que pensa menos que o anterior`() {
        val texto = arquivo(nivel(1, "a", skill = 0, movetime = 300), nivel(2, "b", elo = 1500, movetime = 200))

        CarregadorDeBalanceamento.ler(texto).erroOuNull().shouldBeInstanceOf<ErroBalanceamento.EscadaDaIaFora>()
    }

    @Test
    fun `deve recusar numeracao fora de ordem, id repetido e forca total antes do fim`() {
        val foraDeOrdem = arquivo(nivel(2, "a", skill = 0, movetime = 100))
        val repetido = arquivo(nivel(1, "a", skill = 0, movetime = 100), nivel(2, "a", skill = 1, movetime = 100))
        val totalNoMeio = arquivo(nivel(1, "a", movetime = 100), nivel(2, "b", movetime = 100))

        listOf(foraDeOrdem, repetido, totalNoMeio, arquivo()).forEach {
            CarregadorDeBalanceamento.ler(it).erroOuNull().shouldBeInstanceOf<ErroBalanceamento.EscadaDaIaFora>()
        }
    }

    @Test
    fun `deve recusar valores fora da faixa com o campo na mensagem`() {
        val casos =
            listOf(
                nivel(1, "a", skill = 20, movetime = 100) to "Skill Level",
                nivel(1, "a", elo = 1200, movetime = 100) to "UCI_Elo",
                nivel(1, "a", skill = 1, elo = 1500, movetime = 100) to "não os dois",
                nivel(1, "a", skill = 1, movetime = 0) to "movetime_ms",
                nivel(1, "a", skill = 1, movetime = 600, maximo = 500) to "tempo_maximo_ms",
                nivel(1, "Mago", skill = 1, movetime = 100) to "kebab-case",
            )

        casos.forEach { (nivel, trecho) ->
            val erro = CarregadorDeBalanceamento.ler(arquivo(nivel)).erroOuNull()

            erro.shouldBeInstanceOf<ErroBalanceamento.ForaDaFaixa>()
            erro.mensagem shouldContain "niveis_ia[1]"
            erro.mensagem shouldContain trecho
        }
    }

    @Test
    fun `deve recusar JSON quebrado e campo desconhecido`() {
        val quebrado = CarregadorDeBalanceamento.ler("{ \"niveis_ia\": [")
        val comCampoExtra = arquivo(nivel(1, "a", skill = 0, movetime = 100, extra = true))
        val desconhecido = CarregadorDeBalanceamento.ler(comCampoExtra)

        quebrado.erroOuNull().shouldBeInstanceOf<ErroBalanceamento.JsonInvalido>()
        desconhecido.erroOuNull().shouldBeInstanceOf<ErroBalanceamento.JsonInvalido>()
    }

    @Test
    fun `deve achar o nivel pelo numero`() {
        val balanceamento = (CarregadorDeBalanceamento.doRecurso() as Resultado.Sucesso).valor

        balanceamento.nivelIa(4).id shouldBe "feiticeiro"
    }

    private fun arquivo(vararg niveis: String) = """{ "niveis_ia": [${niveis.joinToString(",")}] }"""

    @Suppress("LongParameterList") // monta um nível de teste com só os campos que importam no caso
    private fun nivel(
        numero: Int,
        id: String,
        skill: Int? = null,
        elo: Int? = null,
        movetime: Long,
        maximo: Long = movetime + 100,
        extra: Boolean = false,
    ): String =
        buildList {
            add("\"numero\": $numero")
            add("\"id\": \"$id\"")
            skill?.let { add("\"skill_level\": $it") }
            elo?.let { add("\"uci_elo\": $it") }
            add("\"movetime_ms\": $movetime")
            add("\"tempo_maximo_ms\": $maximo")
            if (extra) add("\"profundidade\": 5")
        }.joinToString(prefix = "{", postfix = "}")
}

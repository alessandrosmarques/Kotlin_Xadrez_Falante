package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ConfiguracaoCpl
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Test

/** Seção `cpl` válida, para os casos que testam outra parte do arquivo. */
private const val CPL_VALIDO =
    """{ "profundidade_inicial": 10, "profundidade_minima": 6, "profundidade_maxima": 14, "tempo_alvo_ms": 600 }"""

/** Leitura e validação do `balanceamento.json` (passo 32: a escada da IA; passo 34: o CPL). */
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
    fun `deve carregar a configuracao do cpl`() {
        val cpl = CarregadorDeBalanceamento.doRecurso().valorOuNull()?.cpl

        cpl shouldBe
            ConfiguracaoCpl(
                profundidadeInicial = 10,
                profundidadeMinima = 6,
                profundidadeMaxima = 14,
                tempoAlvoMs = 600,
            )
    }

    @Test
    fun `deve recusar cpl com profundidades fora de ordem ou tempo-alvo de mais de 1 s`() {
        val nivel = nivel(1, "a", skill = 0, movetime = 100)
        val casos =
            listOf(
                secaoCpl(inicial = 5, minima = 6, maxima = 14, alvo = 600),
                secaoCpl(inicial = 10, minima = 0, maxima = 14, alvo = 600),
                secaoCpl(inicial = 10, minima = 6, maxima = 14, alvo = 1500),
            )

        casos.forEach { cpl ->
            val erro = CarregadorDeBalanceamento.ler(arquivo(nivel, cpl = cpl)).erroOuNull()

            erro.shouldBeInstanceOf<ErroBalanceamento.ForaDaFaixa>()
            erro.mensagem shouldContain "cpl"
        }
    }

    @Test
    fun `deve carregar a chance de comentar o lance e recusar fora de 0 a 1`() {
        requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).falas.chanceDeComentarOLance shouldBe 0.35
        val texto =
            requireNotNull(
                CarregadorDeBalanceamento::class.java.getResource(RECURSO_DO_BALANCEAMENTO),
            ).readText()

        val erro =
            CarregadorDeBalanceamento
                .ler(texto.replace("\"chance_de_comentar_o_lance\": 0.35", "\"chance_de_comentar_o_lance\": 1.5"))
                .erroOuNull()

        erro.shouldBeInstanceOf<ErroBalanceamento.ForaDaFaixa>()
        erro.mensagem shouldContain "falas"
    }

    @Test
    fun `deve carregar o limite da voz do jogador e recusar fora de 1 a 30 segundos`() {
        requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).falas.limiteDaVozDoJogadorMs shouldBe 8_000L
        val texto =
            requireNotNull(
                CarregadorDeBalanceamento::class.java.getResource(RECURSO_DO_BALANCEAMENTO),
            ).readText()

        val erro =
            CarregadorDeBalanceamento
                .ler(texto.replace("\"limite_da_voz_do_jogador_ms\": 8000", "\"limite_da_voz_do_jogador_ms\": 500"))
                .erroOuNull()

        erro.shouldBeInstanceOf<ErroBalanceamento.ForaDaFaixa>()
        erro.mensagem shouldContain "limite_da_voz_do_jogador_ms"
    }

    @Test
    fun `deve carregar os numeros da personalidade do doc 05`() {
        val personalidade = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).personalidade

        personalidade.confianca.inicial shouldBe 60
        personalidade.confianca.pesoDeLideranca[TipoPeca.DAMA] shouldBe 6
        personalidade.confianca.recusa.lancesEntreRecusas shouldBe 6
        personalidade.confianca.faixaDoCpl(301).demais shouldBe -1
        personalidade.sabedoria.nivelPara(700).id shouldBe "mago"
        personalidade.sabedoria.niveis
            .last()
            .multipv shouldBe 3
        personalidade.xp.porCaptura(TipoPeca.TORRE) shouldBe 15
    }

    @Test
    fun `deve recusar personalidade fora da faixa com o caminho do campo na mensagem`() {
        val nivel = nivel(1, "a", skill = 0, movetime = 100)
        val casos =
            listOf(
                "\"base\":0.2" to "\"base\":1.5",
                "\"inicial\":60" to "\"inicial\":160",
                "\"captura_por_valor\":3" to "\"captura_por_valor\":-3",
                "\"xp_minimo\":300" to "\"xp_minimo\":50",
            )
        val campos = listOf("confianca.recusa.base", "confianca.inicial", "xp.captura_por_valor", "sabedoria[3]")

        casos.zip(campos).forEach { (troca, campo) ->
            val erro =
                CarregadorDeBalanceamento
                    .ler(
                        arquivo(nivel, personalidade = personalidadeValida(troca)),
                    ).erroOuNull()

            erro.shouldBeInstanceOf<ErroBalanceamento.ForaDaFaixa>()
            erro.mensagem shouldContain "personalidade"
            erro.mensagem shouldContain campo
        }
    }

    @Test
    fun `deve recusar peca desconhecida e escopo de dica desconhecido`() {
        val nivel = nivel(1, "a", skill = 0, movetime = 100)

        val peca =
            CarregadorDeBalanceamento.ler(
                arquivo(
                    nivel,
                    personalidade =
                        personalidadeValida("\"rei\":6" to "\"rainha\":6"),
                ),
            )
        val escopo =
            CarregadorDeBalanceamento.ler(
                arquivo(
                    nivel,
                    personalidade =
                        personalidadeValida("\"todos\"" to "\"vizinhas\""),
                ),
            )

        peca.erroOuNull()?.mensagem.orEmpty() shouldContain "peça desconhecida 'rainha'"
        escopo.erroOuNull()?.mensagem.orEmpty() shouldContain "dica_escopo"
    }

    @Test
    fun `deve achar o nivel pelo numero`() {
        val balanceamento = (CarregadorDeBalanceamento.doRecurso() as Resultado.Sucesso).valor

        balanceamento.nivelIa(4).id shouldBe "feiticeiro"
    }

    private fun secaoCpl(
        inicial: Int,
        minima: Int,
        maxima: Int,
        alvo: Long,
    ) = """{ "profundidade_inicial": $inicial, "profundidade_minima": $minima, """ +
        """"profundidade_maxima": $maxima, "tempo_alvo_ms": $alvo }"""

    private fun arquivo(
        vararg niveis: String,
        cpl: String = CPL_VALIDO,
        personalidade: String = personalidadeValida(),
        falas: String = """{ "chance_de_comentar_o_lance": 0.35, "limite_da_voz_do_jogador_ms": 8000 }""",
    ) = """{ "niveis_ia": [${niveis.joinToString(
        ",",
    )}], "cpl": $cpl, "personalidade": $personalidade, "falas": $falas }"""

    /** A seção `personalidade` do arquivo do app, com [troca] aplicada ao texto. */
    private fun personalidadeValida(troca: Pair<String, String>? = null): String {
        val texto =
            requireNotNull(
                CarregadorDeBalanceamento::class.java.getResource(RECURSO_DO_BALANCEAMENTO),
            ).readText()
        val secao =
            Json
                .parseToJsonElement(texto)
                .jsonObject
                .getValue("personalidade")
                .toString()
        return if (troca ==
            null
        ) {
            secao
        } else {
            secao.replace(troca.first, troca.second).also { check(it != secao) { "troca sem efeito: $troca" } }
        }
    }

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

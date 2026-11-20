package io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.regrasDeConfiancaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import kotlin.random.Random

/**
 * O modelo de confiança reproduz as tabelas do doc 05 §2 (passo 38): valores e regressão (§2.1),
 * moral e contágio (§2.2), cada linha dos gatilhos (§2.3) e as faixas (§2.4).
 */
class ModeloDeConfiancaTest {
    private val modelo = ModeloDeConfianca(regrasDeConfiancaDoDoc05())

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    /** As 16 peças das brancas nas casas de origem. */
    private val todasVivas: Map<IdPersonagem, PecaEmJogo> =
        IdPersonagem.TODOS.associateWith { PecaEmJogo(it.tipo, it.casaInicial(Cor.BRANCA)) }

    /** Um exército com todos em [base] e alguns valores trocados. */
    private fun exercito(
        base: Int,
        vararg trocas: Pair<String, Int>,
    ): ConfiancaDoExercito =
        ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { base } + trocas.associate { (c, v) -> id(c) to v })

    private val cavalo = id("cavalo-g1")

    /** Doc 05 §2.3, as linhas de qualidade do lance: CPL → (peça movida, cada uma das outras). */
    @TestFactory
    fun `deve reproduzir a tabela de gatilhos por CPL`() =
        listOf(
            0 to (3 to 0),
            10 to (3 to 0),
            11 to (1 to 0),
            50 to (1 to 0),
            51 to (-2 to 0),
            100 to (-2 to 0),
            101 to (-5 to 0),
            300 to (-5 to 0),
            301 to (-10 to -1),
            2_000 to (-10 to -1),
        ).map { (cpl, esperado) ->
            DynamicTest.dynamicTest("CPL $cpl → $esperado") {
                val depois =
                    modelo.aplicar(
                        modelo.exercitoNovo(),
                        EventoDeConfianca.LanceAvaliado(cavalo, cpl),
                        todasVivas,
                    )

                depois.de(cavalo) shouldBe 60 + esperado.first
                (IdPersonagem.TODOS - cavalo).forEach { depois.de(it) shouldBe 60 + esperado.second }
            }
        }

    /** Doc 05 §2.3, as linhas da dica: quanto a peça que deu a dica muda. */
    @TestFactory
    fun `deve reproduzir a tabela de gatilhos da dica`() =
        listOf(
            "seguiu a dica" to (EventoDeConfianca.DicaSeguida(cavalo) to 4),
            "ignorou e jogou 100 cp pior" to (EventoDeConfianca.DicaIgnorada(cavalo, 100) to -6),
            "ignorou e jogou 400 cp pior" to (EventoDeConfianca.DicaIgnorada(cavalo, 400) to -6),
            "ignorou e jogou 99 cp pior" to (EventoDeConfianca.DicaIgnorada(cavalo, 99) to 0),
            "ignorou e jogou 30 cp pior" to (EventoDeConfianca.DicaIgnorada(cavalo, 30) to 0),
            "ignorou e jogou 29 cp pior (respeito)" to (EventoDeConfianca.DicaIgnorada(cavalo, 29) to 1),
            "ignorou e jogou melhor que a dica" to (EventoDeConfianca.DicaIgnorada(cavalo, -80) to 1),
        ).map { (nome, caso) ->
            DynamicTest.dynamicTest(nome) {
                val (evento, delta) = caso

                modelo.variacoes(evento, todasVivas) shouldBe if (delta == 0) emptyMap() else mapOf(cavalo to delta)
            }
        }

    /** Doc 05 §2.3, as linhas de fim de partida: todas, inclusive as capturadas, porque todas jogaram. */
    @TestFactory
    fun `deve reproduzir a tabela de gatilhos do fim da partida para as 16`() =
        listOf(
            Desfecho.VITORIA to 10,
            Desfecho.EMPATE to 2,
            Desfecho.DERROTA to -5,
            Desfecho.ABANDONO to -8,
        ).map { (desfecho, delta) ->
            DynamicTest.dynamicTest("$desfecho → $delta") {
                val soReiVivo = mapOf(id("rei-e1") to PecaEmJogo(TipoPeca.REI, casa("e1")))

                val depois = modelo.aplicar(modelo.exercitoNovo(), EventoDeConfianca.FimDaPartida(desfecho), soReiVivo)

                IdPersonagem.TODOS.forEach { depois.de(it) shouldBe 60 + delta }
            }
        }

    @Test
    fun `deve abalar mais as vizinhas da casa do sacrificio a toa`() {
        // Dado: a captura foi em d4; algumas vivas espalhadas (a capturada já não está entre elas)
        val vivas =
            mapOf(
                id("rei-e1") to PecaEmJogo(TipoPeca.REI, casa("e1")),
                id("peao-c2") to PecaEmJogo(TipoPeca.PEAO, casa("c2")),
                id("bispo-f1") to PecaEmJogo(TipoPeca.BISPO, casa("f6")),
                id("cavalo-b1") to PecaEmJogo(TipoPeca.CAVALO, casa("g4")),
                id("torre-a1") to PecaEmJogo(TipoPeca.TORRE, casa("d6")),
            )

        // Quando
        val variacoes = modelo.variacoes(EventoDeConfianca.SacrificioAToa(casa("d4")), vivas)

        // Então: a até 2 casas (como o rei anda) −6; as outras vivas −2; capturadas não mudam
        variacoes shouldBe
            mapOf(
                id("rei-e1") to -2,
                id("peao-c2") to -6,
                id("bispo-f1") to -6,
                id("cavalo-b1") to -2,
                id("torre-a1") to -6,
            )
    }

    @Test
    fun `deve dar mais um a todas as vivas no sacrificio com proposito`() {
        val vivas = todasVivas - id("peao-e2")

        val variacoes = modelo.variacoes(EventoDeConfianca.SacrificioComProposito, vivas)

        variacoes shouldBe vivas.keys.associateWith { 1 }
    }

    @Test
    fun `deve classificar o sacrificio pela queda da avaliacao e pelo material`() {
        modelo.classificarSacrificio(queda = 150, recuperouMaterial = false) shouldBe Sacrificio.A_TOA
        modelo.classificarSacrificio(queda = 600, recuperouMaterial = false) shouldBe Sacrificio.A_TOA
        modelo.classificarSacrificio(queda = 150, recuperouMaterial = true) shouldBe null
        modelo.classificarSacrificio(queda = 149, recuperouMaterial = false) shouldBe null
        modelo.classificarSacrificio(queda = 0, recuperouMaterial = false) shouldBe Sacrificio.COM_PROPOSITO
        modelo.classificarSacrificio(queda = -200, recuperouMaterial = false) shouldBe Sacrificio.COM_PROPOSITO
    }

    @Test
    fun `deve comecar em 60 e prender a confianca entre 0 e 100`() {
        val novo = modelo.exercitoNovo()
        val quase = exercito(60, "rei-e1" to 98, "dama-d1" to 3)

        val vitoria = modelo.aplicar(quase, EventoDeConfianca.FimDaPartida(Desfecho.VITORIA), todasVivas)
        val abandono = modelo.aplicar(quase, EventoDeConfianca.FimDaPartida(Desfecho.ABANDONO), todasVivas)

        IdPersonagem.TODOS.forEach { novo.de(it) shouldBe 60 }
        vitoria.de(id("rei-e1")) shouldBe 100
        abandono.de(id("dama-d1")) shouldBe 0
    }

    /** Doc 05 §2.1: `c = c + 0,2 × (60 − c)`. */
    @Test
    fun `deve regredir 20 por cento em direcao a 60 entre partidas`() {
        val antes = exercito(60, "rei-e1" to 10, "dama-d1" to 100, "torre-a1" to 35, "peao-a2" to 0)

        val depois = modelo.entrePartidas(antes)

        depois.de(id("rei-e1")) shouldBe 20
        depois.de(id("dama-d1")) shouldBe 92
        depois.de(id("torre-a1")) shouldBe 40
        depois.de(id("peao-a2")) shouldBe 12
        depois.de(id("peao-b2")) shouldBe 60
    }

    /** Doc 05 §2.2: média das vivas ponderada pela liderança (peão 1, cavalo 3, bispo 3, torre 4, dama 6, rei 6). */
    @Test
    fun `deve calcular a moral ponderada so pelas vivas`() {
        // Pesos do exército inteiro: 8 + 6 + 6 + 8 + 6 + 6 = 40
        val exercito = exercito(10, "rei-e1" to 90)

        modelo.moral(exercito, todasVivas) shouldBe (22.0 plusOrMinus 1e-9)
        // Só o rei e um peão vivos: (6 × 90 + 1 × 10) / 7
        val poucas = todasVivas.filterKeys { it == id("rei-e1") || it == id("peao-a2") }
        modelo.moral(exercito, poucas) shouldBe ((550.0 / 7) plusOrMinus 1e-9)
    }

    @Test
    fun `deve pesar o peao promovido como a peca que ele virou`() {
        val exercito = exercito(60, "peao-a2" to 0)
        val vivas =
            mapOf(
                id("rei-e1") to PecaEmJogo(TipoPeca.REI, casa("e1")),
                id("peao-a2") to PecaEmJogo(TipoPeca.DAMA, casa("a8")),
            )

        // (6 × 60 + 6 × 0) / 12: a dama nova pesa 6, não 1
        modelo.moral(exercito, vivas) shouldBe (30.0 plusOrMinus 1e-9)
    }

    /** Doc 05 §2.2: "um exército desconfiado arrasta até as peças leais (afeta outras peças)". */
    @Test
    fun `deve puxar a confianca efetiva pela moral nos dois sentidos`() {
        // Rei leal (80) num exército desconfiado (10): M = 20,5, ce = 0,8 × 80 + 0,2 × 20,5 = 68,1
        val desconfiado = exercito(10, "rei-e1" to 80)
        val ceDoRei = modelo.efetiva(desconfiado, id("rei-e1"), todasVivas)

        // Peão magoado (20) num exército confiante (80): M = 78,5, ce = 16 + 15,7 = 31,7
        val confiante = exercito(80, "peao-a2" to 20)
        val ceDoPeao = modelo.efetiva(confiante, id("peao-a2"), todasVivas)

        ceDoRei shouldBe (68.1 plusOrMinus 1e-9)
        modelo.faixa(ceDoRei) shouldBe FaixaDeComportamento.NEUTRA
        ceDoPeao shouldBe (31.7 plusOrMinus 1e-9)
        modelo.faixa(ceDoPeao) shouldBe FaixaDeComportamento.DESCONFIADA
    }

    @Test
    fun `deve contagiar o exercito quando a capivarada derruba a moral`() {
        // Uma peça neutra em 45 vira desconfiada sem ter jogado: a capivarada mexe na dela e na moral
        val antes = exercito(45)
        val peao = id("peao-h2")
        val faixaAntes = modelo.faixa(modelo.efetiva(antes, peao, todasVivas))

        val depois =
            (1..5).fold(antes) { exercito, _ ->
                modelo.aplicar(exercito, EventoDeConfianca.LanceAvaliado(id("dama-d1"), 900), todasVivas)
            }

        faixaAntes shouldBe FaixaDeComportamento.NEUTRA
        // 45 − 5 × 1 = 40; a dama cai a 0 e a moral a 34: ce = 0,8 × 40 + 0,2 × 34 = 38,8
        depois.de(peao) shouldBe 40
        modelo.faixa(modelo.efetiva(depois, peao, todasVivas)) shouldBe FaixaDeComportamento.DESCONFIADA
    }

    /** Doc 05 §2.4: ≥ 70 leal, 40–69 neutra, 30–39 desconfiada, < 30 rebelde (passo 45). */
    @TestFactory
    fun `deve reproduzir a tabela de faixas de comportamento`() =
        listOf(
            100.0 to FaixaDeComportamento.LEAL,
            70.0 to FaixaDeComportamento.LEAL,
            69.99 to FaixaDeComportamento.NEUTRA,
            40.0 to FaixaDeComportamento.NEUTRA,
            39.99 to FaixaDeComportamento.DESCONFIADA,
            30.0 to FaixaDeComportamento.DESCONFIADA,
            29.99 to FaixaDeComportamento.REBELDE,
            0.0 to FaixaDeComportamento.REBELDE,
        ).map { (ce, faixa) -> DynamicTest.dynamicTest("ce $ce → $faixa") { modelo.faixa(ce) shouldBe faixa } }

    /**
     * Determinismo (RNF-12): partidas sorteadas com semente dão sempre o mesmo exército, refazer
     * pelo histórico dá o mesmo que aplicar um a um, e a confiança nunca sai de 0..100.
     */
    @TestFactory
    fun `deve dar o mesmo exercito para o mesmo historico sorteado com semente`() =
        listOf(1L, 42L, 2_026L, -7L).map { semente ->
            DynamicTest.dynamicTest("semente $semente") {
                val eventos = eventosSorteados(Random(semente))

                val umAUm =
                    eventos.fold(
                        modelo.exercitoNovo(),
                    ) { exercito, evento -> modelo.aplicar(exercito, evento, todasVivas) }
                // Desfazer metade e refazer: parte do estado salvo no meio e continua pelo histórico
                val meio =
                    eventos
                        .take(
                            150,
                        ).fold(
                            modelo.exercitoNovo(),
                        ) { exercito, evento -> modelo.aplicar(exercito, evento, todasVivas) }
                val refeito =
                    eventos
                        .drop(
                            150,
                        ).fold(meio) { exercito, evento -> modelo.aplicar(exercito, evento, todasVivas) }
                val deNovo = eventosSorteados(Random(semente))

                deNovo shouldBe eventos
                refeito shouldBe umAUm
                umAUm.valores.values.all { it in 0..100 } shouldBe true
            }
        }

    private fun eventosSorteados(sorteio: Random): List<EventoDeConfianca> =
        List(300) {
            val peca = IdPersonagem.TODOS.random(sorteio)
            when (sorteio.nextInt(6)) {
                0 -> EventoDeConfianca.LanceAvaliado(peca, sorteio.nextInt(0, 1_000))
                1 -> EventoDeConfianca.DicaSeguida(peca)
                2 -> EventoDeConfianca.DicaIgnorada(peca, sorteio.nextInt(-200, 400))
                3 -> EventoDeConfianca.SacrificioAToa(Casa.TODAS.random(sorteio))
                4 -> EventoDeConfianca.SacrificioComProposito
                else -> EventoDeConfianca.FimDaPartida(Desfecho.entries.random(sorteio))
            }
        }
}

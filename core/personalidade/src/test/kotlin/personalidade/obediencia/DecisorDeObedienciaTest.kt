package io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.regrasDeConfiancaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/**
 * Obediência e recusa (passo 39, doc 05 §2.4–2.5, ADR-004): um teste para cada caso de obediência
 * forçada, a recusa nunca acontecendo quando a peça é obrigada, o limite de frustração, a opção
 * "Recusas desligadas" e o sorteio determinístico por peça e por lance (RF-25).
 */
class DecisorDeObedienciaTest {
    private val decisor = DecisorDeObediencia(regrasDeConfiancaDoDoc05())

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun posicao(fen: String): Posicao = (Fen.ler(fen) as Resultado.Sucesso).valor

    private fun livre(
        semente: Long,
        ply: Int = 10,
    ) = ContextoDoToque(semente = semente, ply = ply, lancesDesdeAUltimaRecusa = null)

    /** Rei em a1 encurralado pela dama em b2, que ele pode capturar: Rxb2 é o único lance. */
    private val unicoLance = posicao("k7/8/8/8/8/8/1q6/K7 w - - 0 1")

    /** Rei em a1 afogado pela dama em b3; só o peão de h2 anda (h3 ou h4). */
    private val unicaPeca = posicao("k7/8/8/8/8/1q6/7P/K7 w - - 0 1")

    /** Xeque da torre em h1; o cavalo em h8 não bloqueia nem captura, só o rei sai (a2 ou b2). */
    private val unicaSaidaDoXeque = posicao("k6N/8/8/8/8/8/8/K6r w - - 0 1")

    @Test
    fun `deve obrigar a peca que tem o unico lance legal`() {
        GeradorLegal.lances(unicoLance).map { it.uci } shouldBe listOf("a1b2")

        decisor.obrigacao(unicoLance, casa("a1")) shouldBe Obrigacao.UNICO_LANCE
    }

    @Test
    fun `deve obrigar a unica peca com lances legais`() {
        GeradorLegal.lances(unicaPeca).map { it.uci }.toSet() shouldBe setOf("h2h3", "h2h4")

        decisor.obrigacao(unicaPeca, casa("h2")) shouldBe Obrigacao.UNICA_PECA
        // O rei afogado nem pode ser escolhido: não há o que obrigar
        decisor.obrigacao(unicaPeca, casa("a1")).shouldBeNull()
    }

    @Test
    fun `deve obrigar a unica peca que tira o rei do xeque`() {
        GeradorLegal.lances(unicaSaidaDoXeque).map { it.uci }.toSet() shouldBe setOf("a1a2", "a1b2")

        decisor.obrigacao(unicaSaidaDoXeque, casa("a1")) shouldBe Obrigacao.UNICA_SAIDA_DO_XEQUE
        decisor.obrigacao(unicaSaidaDoXeque, casa("h8")).shouldBeNull()
    }

    @Test
    fun `nao deve obrigar quando mais de uma peca tira o rei do xeque`() {
        // A torre em h1 dá xeque; a torre branca em d5 pode bloquear em d1, e o rei também foge
        val doisSalvam = posicao("k7/8/8/3R4/8/8/8/K6r w - - 0 1")

        decisor.obrigacao(doisSalvam, casa("a1")).shouldBeNull()
        decisor.obrigacao(doisSalvam, casa("d5")).shouldBeNull()
        decisor.obrigacao(Posicao.inicial(), casa("g1")).shouldBeNull()
    }

    /** Critério do passo 39: a peça obrigada nunca recusa, nem com confiança zero (chance de 70%). */
    @TestFactory
    fun `nunca deve recusar quando a peca e obrigada`() =
        listOf(
            Triple(unicoLance, "a1", "rei-e1"),
            Triple(unicaPeca, "h2", "peao-h2"),
            Triple(unicaSaidaDoXeque, "a1", "rei-e1"),
        ).map { (posicao, origem, codigo) ->
            val obrigacao = requireNotNull(decisor.obrigacao(posicao, casa(origem)))
            DynamicTest.dynamicTest("$obrigacao") {
                val decisoes =
                    (0L until 2_000L).map { semente ->
                        decisor.decidir(
                            id(codigo),
                            ce = 0.0,
                            contexto = livre(semente, ply = semente.toInt() % 200),
                            obrigacao = obrigacao,
                        )
                    }

                // A rebelde obrigada vai, mas sempre reclama
                decisoes.toSet() shouldBe setOf(Obediencia.RECLAMA)
            }
        }

    @Test
    fun `deve recusar a rebelde livre na proporcao da formula`() {
        val decisoes =
            (0L until 4_000L).map {
                decisor.decidir(id("cavalo-g1"), ce = 0.0, contexto = livre(it), obrigacao = null)
            }

        decisoes.toSet() shouldBe setOf(Obediencia.RECUSA, Obediencia.RECLAMA)
        (decisoes.count { it == Obediencia.RECUSA } / 4_000.0) shouldBe (0.7 plusOrMinus 0.03)
    }

    /** Doc 05 §2.5 (passo 45): `p = 0,5 × ((30 − ce) / 30)^2 + 0,2` (ce 29 → ~20%; ce 0 → 70%). */
    @Test
    fun `deve calcular a chance de recusa do doc 05`() {
        decisor.chanceDeRecusa(0.0) shouldBe (0.7 plusOrMinus 1e-9)
        decisor.chanceDeRecusa(-5.0) shouldBe (0.7 plusOrMinus 1e-9)
        decisor.chanceDeRecusa(15.0) shouldBe (0.325 plusOrMinus 1e-9)
        decisor.chanceDeRecusa(27.0) shouldBe (0.205 plusOrMinus 1e-9)
        decisor.chanceDeRecusa(30.0) shouldBe 0.0
        decisor.chanceDeRecusa(85.0) shouldBe 0.0
    }

    @Test
    fun `deve reclamar sem recusar na faixa desconfiada e obedecer nas faixas leal e neutra`() {
        val desconfiada =
            (0L until 4_000L).map {
                decisor.decidir(id("peao-e2"), ce = 35.0, contexto = livre(it), obrigacao = null)
            }
        val neutra =
            (0L until 500L).map {
                decisor.decidir(
                    id("peao-e2"),
                    ce = 40.0,
                    contexto = livre(it),
                    obrigacao = null,
                )
            }
        val leal =
            (0L until 500L).map {
                decisor.decidir(
                    id("peao-e2"),
                    ce = 95.0,
                    contexto = livre(it),
                    obrigacao = null,
                )
            }

        desconfiada.toSet() shouldBe setOf(Obediencia.RECLAMA, Obediencia.OBEDECE)
        (desconfiada.count { it == Obediencia.RECLAMA } / 4_000.0) shouldBe (0.35 plusOrMinus 0.03)
        neutra.toSet() shouldBe setOf(Obediencia.OBEDECE)
        leal.toSet() shouldBe setOf(Obediencia.OBEDECE)
    }

    /** RF-25: tocar de novo a mesma peça no mesmo lance (ou desfazer e refazer) dá o mesmo resultado. */
    @Test
    fun `deve decidir sempre o mesmo para a mesma peca no mesmo lance`() {
        val contextos =
            (0 until 300).map {
                ContextoDoToque(
                    semente = 2_026L,
                    ply = it,
                    lancesDesdeAUltimaRecusa = null,
                )
            }

        val primeira = contextos.map { decisor.decidir(id("bispo-c1"), 5.0, it, null) }
        val segunda = contextos.map { decisor.decidir(id("bispo-c1"), 5.0, it, null) }
        val outraPeca = contextos.map { decisor.decidir(id("bispo-f1"), 5.0, it, null) }

        segunda shouldBe primeira
        // O sorteio muda com o lance e com a peça
        primeira.toSet() shouldBe setOf(Obediencia.RECUSA, Obediencia.RECLAMA)
        (outraPeca == primeira) shouldBe false
    }

    /** A peça que recusou cede depois de 1 a 3 insistências, sempre o mesmo número no lance. */
    @Test
    fun `deve sortear as insistencias para ceder na faixa e sempre iguais no lance`() {
        val contextos = (0 until 600).map { livre(semente = 7L, ply = it) }

        val numeros = contextos.map { decisor.insistenciasParaCeder(id("cavalo-g1"), it) }

        contextos.map { decisor.insistenciasParaCeder(id("cavalo-g1"), it) } shouldBe numeros
        numeros.toSet() shouldBe setOf(1, 2, 3)
        // Uniforme: cada número sai em cerca de um terço dos lances
        numeros
            .groupingBy { it }
            .eachCount()
            .values
            .forEach { (it / 600.0) shouldBe (1 / 3.0 plusOrMinus 0.07) }
    }

    @Test
    fun `nao deve recusar de novo antes de 6 lances do jogador nem duas vezes no mesmo lance`() {
        fun recusas(desde: Int?) =
            (0L until 1_000L).count {
                val contexto = ContextoDoToque(semente = it, ply = 20, lancesDesdeAUltimaRecusa = desde)
                decisor.decidir(id("dama-d1"), 0.0, contexto, null) == Obediencia.RECUSA
            }

        recusas(desde = 0) shouldBe 0
        recusas(desde = 1) shouldBe 0
        recusas(desde = 5) shouldBe 0
        (recusas(desde = 6) > 0) shouldBe true
        (recusas(desde = null) > 0) shouldBe true
    }

    @Test
    fun `nunca deve recusar com as recusas desligadas`() {
        val decisoes =
            (0L until 2_000L).map {
                val contexto =
                    ContextoDoToque(semente = it, ply = 3, lancesDesdeAUltimaRecusa = null, recusasLigadas = false)
                decisor.decidir(id("torre-a1"), 0.0, contexto, null)
            }

        decisoes.toSet() shouldBe setOf(Obediencia.RECLAMA)
    }

    /** Uma partida inteira de rebeldes, com semente: nunca duas recusas a menos de 3 lances uma da outra. */
    @Test
    fun `deve respeitar o limite de frustracao ao longo de uma partida`() {
        var desde: Int? = null
        val lancesComRecusa = mutableListOf<Int>()
        for (lance in 0 until 200) {
            // Toca peças rebeldes até uma obedecer; cada recusa conta para o limite
            for (peca in IdPersonagem.TODOS) {
                val contexto = ContextoDoToque(semente = 77L, ply = lance * 2, lancesDesdeAUltimaRecusa = desde)
                if (decisor.decidir(peca, 0.0, contexto, null) != Obediencia.RECUSA) break
                lancesComRecusa += lance
                desde = 0
            }
            desde = desde?.plus(1)
        }

        (lancesComRecusa.size > 10) shouldBe true
        lancesComRecusa.zipWithNext().all { (a, b) -> b - a >= 3 } shouldBe true
    }
}

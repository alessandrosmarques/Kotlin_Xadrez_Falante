package io.github.alessandrosmarques.xadrezbruxo.personalidade.dica

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.AlcanceDaDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.NivelDeSabedoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.escadaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.regrasDeConfiancaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.Tatica
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * A dica filtrada pela sabedoria (passo 41, doc 05 §3.2). Critério do passo: em posições de teste,
 * o nível 1 só sugere o próprio movimento e o nível 5 alerta as táticas do adversário.
 */
class ConselheiroTest {
    private val conselheiro = Conselheiro(regrasDeConfiancaDoDoc05().dicaEspontanea)
    private val niveis = escadaDoDoc05().niveis

    private fun nivel(numero: Int): NivelDeSabedoria = niveis[numero - 1]

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun posicao(fen: String): Posicao = (Fen.ler(fen) as Resultado.Sucesso).valor

    private fun lance(
        posicao: Posicao,
        uci: String,
    ): Lance = GeradorLegal.lances(posicao).single { it.uci == uci }

    /**
     * Brancas jogam. O cavalo preto em c2 faz garfo na torre de a1 e na dama de e3, as duas sem
     * defesa; o peão de b2 também está pendurado (a torre preta de b8 o ataca e ninguém o defende).
     */
    private val garfoDoAdversario = posicao("1r4k1/8/8/8/8/4Q3/1Pn5/R5K1 w - - 0 1")

    /** O motor gosta mais da dama, depois da torre: a melhor linha não é da peça que aconselha. */
    private fun linhasDoMotor(posicao: Posicao): List<LinhaDoMotor> {
        val dama = lance(posicao, "e3c3")
        val torre = lance(posicao, "a1a7")
        val posDaDama = posicao.aplicar(dama)
        val resposta = GeradorLegal.lances(posDaDama).first()
        return listOf(
            LinhaDoMotor(dama, 120, listOf(dama, resposta)),
            LinhaDoMotor(torre, 40, listOf(torre)),
        )
    }

    @Test
    fun `deve pedir ao motor so os lances da propria peca nos niveis 1 e 2`() {
        val pedido1 = conselheiro.pedido(nivel(1), garfoDoAdversario, casa("a1"))
        val pedido2 = conselheiro.pedido(nivel(2), garfoDoAdversario, casa("a1"))

        pedido1?.lancesProcurados?.map { it.origem }?.toSet() shouldBe setOf(casa("a1"))
        pedido1?.lancesProcurados?.size shouldBe GeradorLegal.lancesDa(garfoDoAdversario, casa("a1")).size
        pedido1?.profundidade shouldBe 1
        pedido2?.profundidade shouldBe 4
        pedido2?.multipv shouldBe 1
    }

    @Test
    fun `deve pedir todos os lances nos niveis altos e tres linhas no arquimago`() {
        val pedido3 = conselheiro.pedido(nivel(3), garfoDoAdversario, casa("a1"))
        val pedido5 = conselheiro.pedido(nivel(5), garfoDoAdversario, casa("a1"))

        pedido3 shouldBe PedidoDeDica(emptyList(), 8, 1)
        pedido5 shouldBe PedidoDeDica(emptyList(), 16, 3)
    }

    @Test
    fun `nao deve consultar o motor quando a peca de nivel baixo nao tem lance`() {
        // Na posição inicial a torre de a1 está presa
        conselheiro.pedido(nivel(1), Posicao.inicial(), casa("a1")).shouldBeNull()
        conselheiro.pedido(nivel(3), Posicao.inicial(), casa("a1")) shouldBe PedidoDeDica(emptyList(), 8, 1)
    }

    /** Critério do passo 41: o nível 1 só sugere o próprio movimento, mesmo com a melhor linha de outra peça. */
    @Test
    fun `nivel 1 deve sugerir so o proprio movimento e nao alertar nada`() {
        val linhas = linhasDoMotor(garfoDoAdversario)

        val dica = conselheiro.montar(garfoDoAdversario, id("torre-a1"), casa("a1"), nivel(1), linhas)

        dica.lance?.uci shouldBe "a1a7"
        dica.lance?.origem shouldBe casa("a1")
        dica.alertas shouldBe emptyList()
        dica.plano shouldBe emptyList()
        dica.alternativas shouldBe emptyList()
    }

    @Test
    fun `nivel 1 deve ficar sem lance se o motor so falou de outras pecas`() {
        val soDaDama = linhasDoMotor(garfoDoAdversario).take(1)

        conselheiro.montar(garfoDoAdversario, id("torre-a1"), casa("a1"), nivel(1), soDaDama).lance.shouldBeNull()
    }

    @Test
    fun `nivel 2 deve alertar so se a propria peca esta atacada e sem defesa`() {
        val doPeao = conselheiro.montar(garfoDoAdversario, id("peao-b2"), casa("b2"), nivel(2), emptyList())
        val daTorre = conselheiro.montar(garfoDoAdversario, id("torre-a1"), casa("a1"), nivel(2), emptyList())
        val doRei = conselheiro.montar(garfoDoAdversario, id("rei-e1"), casa("g1"), nivel(2), emptyList())

        doPeao.alertas shouldBe listOf(Alerta.PecaAmeacada(casa("b2")))
        daTorre.alertas shouldBe listOf(Alerta.PecaAmeacada(casa("a1")))
        // O rei não está ameaçado: no nível 2 ele não fala das outras peças
        doRei.alertas shouldBe emptyList()
    }

    @Test
    fun `nivel 3 deve sugerir lance de outra peca e alertar ameacas a qualquer peca`() {
        val dica =
            conselheiro.montar(
                garfoDoAdversario,
                id("torre-a1"),
                casa("a1"),
                nivel(3),
                linhasDoMotor(garfoDoAdversario),
            )

        dica.lance?.uci shouldBe "e3c3"
        dica.alertas
            .filterIsInstance<Alerta.PecaAmeacada>()
            .map { it.casa }
            .toSet() shouldBe
            setOf(casa("a1"), casa("b2"), casa("e3"))
        dica.alertas.none { it is Alerta.TaticaContra || it is Alerta.TaticaAFavor } shouldBe true
    }

    /** Critério do passo 41: o nível 5 (e já o 4) alerta as táticas do adversário. */
    @Test
    fun `nivel 5 deve alertar o garfo do adversario e explicar o plano`() {
        val linhas = linhasDoMotor(garfoDoAdversario)

        val dica = conselheiro.montar(garfoDoAdversario, id("rei-e1"), casa("g1"), nivel(5), linhas)
        val doMago = conselheiro.montar(garfoDoAdversario, id("rei-e1"), casa("g1"), nivel(4), linhas)

        val garfos =
            dica.alertas
                .filterIsInstance<Alerta.TaticaContra>()
                .map { it.tatica }
                .filterIsInstance<Tatica.Garfo>()
        garfos.single().atacante shouldBe casa("c2")
        garfos.single().alvos.toSet() shouldBe setOf(casa("a1"), casa("e3"))
        dica.plano shouldBe linhas.first().variante
        dica.alternativas.map { it.uci } shouldBe listOf("a1a7")
        // O mago também nomeia o garfo, mas não explica o plano
        doMago.alertas.filterIsInstance<Alerta.TaticaContra>().isNotEmpty() shouldBe true
        doMago.plano shouldBe emptyList()
    }

    @Test
    fun `deve seguir a ordem dos alcances na escada do doc 05`() {
        niveis.map { it.alcance } shouldBe AlcanceDaDica.entries
    }

    @Test
    fun `deve oferecer dica sozinha na proporcao de cada faixa e nunca desconfiada`() {
        fun proporcao(faixa: FaixaDeComportamento) =
            (0L until 4_000L).count { conselheiro.ofereceSozinha(faixa, id("bispo-c1"), it, 12) } / 4_000.0

        proporcao(FaixaDeComportamento.LEAL) shouldBe (0.3 plusOrMinus 0.03)
        proporcao(FaixaDeComportamento.NEUTRA) shouldBe (0.1 plusOrMinus 0.02)
        proporcao(FaixaDeComportamento.DESCONFIADA) shouldBe 0.0
        proporcao(FaixaDeComportamento.REBELDE) shouldBe 0.0
    }

    @Test
    fun `deve decidir a dica espontanea sempre igual para a mesma peca no mesmo lance`() {
        val primeira =
            (0 until 200).map {
                conselheiro.ofereceSozinha(
                    FaixaDeComportamento.LEAL,
                    id("dama-d1"),
                    99L,
                    it,
                )
            }
        val segunda =
            (0 until 200).map {
                conselheiro.ofereceSozinha(
                    FaixaDeComportamento.LEAL,
                    id("dama-d1"),
                    99L,
                    it,
                )
            }

        segunda shouldBe primeira
        primeira.toSet() shouldBe setOf(true, false)
    }
}

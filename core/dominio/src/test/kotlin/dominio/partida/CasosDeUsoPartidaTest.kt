package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.San
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CasosDeUsoPartidaTest {
    private val jogar = JogarLance()
    private val desfazer = DesfazerLance()
    private val encerrar = EncerrarPartida()

    /** Joga os lances em UCI a partir de [estado], falhando o teste se algum não for legal. */
    private fun jogarTudo(
        estado: EstadoPartida,
        vararg ucis: String,
    ): EstadoPartida =
        ucis.fold(estado) { atual, uci ->
            requireNotNull(jogar(atual, uci).valorOuNull()) { "lance $uci recusado em ${atual.lances.map { it.uci }}" }
        }

    private val nova = EstadoPartida.doHistorico()

    @Nested
    inner class Jogar {
        @Test
        fun `deve acrescentar o lance e mudar a posicao`() {
            // Quando
            val depois = jogarTudo(nova, "e2e4")

            // Então
            depois.lances.map { it.uci } shouldBe listOf("e2e4")
            depois.posicao.vez shouldBe Cor.PRETA
            depois.ultimoLance?.uci shouldBe "e2e4"
            depois.posicoes.size shouldBe 2
            depois.acabou shouldBe false
        }

        @Test
        fun `deve recusar lance ilegal sem mudar o estado`() {
            // Peão de e2 não vai a e5
            val ilegal = Lance(requireNotNull(Casa.doNome("e2")), requireNotNull(Casa.doNome("e5")))

            jogar(nova, ilegal).erroOuNull() shouldBe ErroPartida.LanceIlegal(ilegal)
            jogar(nova, "e2e5").erroOuNull() shouldBe ErroPartida.LanceDesconhecido("e2e5")
        }

        @Test
        fun `deve encerrar a partida no xeque-mate`() {
            // Mate do louco: 1.f3 e5 2.g4 Dh4#
            val mate = jogarTudo(nova, "f2f3", "e7e5", "g2g4", "d8h4")

            mate.resultado shouldBe ResultadoPartida.XequeMate(Cor.PRETA)
            mate.resultado?.notacaoPgn shouldBe "0-1"
            jogar(mate, "a2a3").erroOuNull() shouldBe ErroPartida.PartidaEncerrada
        }

        @Test
        fun `deve encerrar a partida no afogamento`() {
            // Dama a f7 afoga o rei preto em h8
            val inicial = requireNotNull(Fen.ler("7k/8/6K1/8/8/8/8/5Q2 w - - 0 1").valorOuNull())

            val afogado = jogarTudo(EstadoPartida.doHistorico(inicial), "f1f7")

            afogado.resultado shouldBe ResultadoPartida.Empate(MotivoEmpate.AFOGAMENTO)
            afogado.resultado?.notacaoPgn shouldBe "1/2-1/2"
        }
    }

    @Nested
    inner class Desfazer {
        @Test
        fun `deve voltar exatamente ao estado anterior`() {
            // Dado
            val antes = jogarTudo(nova, "e2e4", "e7e5", "g1f3")

            // Quando: joga e desfaz
            val depois = jogarTudo(antes, "b8c6")
            val desfeito = requireNotNull(desfazer(depois).valorOuNull())

            // Então: igual ao recalculado do zero, e refazer dá o mesmo estado de antes
            desfeito shouldBe antes
            desfeito.posicao shouldBe antes.posicao
            jogarTudo(desfeito, "b8c6") shouldBe depois
        }

        @Test
        fun `deve reabrir a partida ao desfazer o mate`() {
            val mate = jogarTudo(nova, "f2f3", "e7e5", "g2g4", "d8h4")

            val desfeito = requireNotNull(desfazer(mate).valorOuNull())

            desfeito.resultado.shouldBeNull()
            desfeito.lances.size shouldBe 3
        }

        @Test
        fun `nao deve desfazer sem lances`() {
            desfazer(nova).erroOuNull() shouldBe ErroPartida.NadaParaDesfazer
        }
    }

    @Nested
    inner class Encerrar {
        @Test
        fun `deve dar a vitoria ao outro lado no abandono`() {
            val abandonada = requireNotNull(encerrar(nova, Encerramento.Abandonar(Cor.BRANCA)).valorOuNull())

            val resultado = abandonada.resultado.shouldBeInstanceOf<ResultadoPartida.Abandono>()
            resultado.vencedor shouldBe Cor.PRETA
            resultado.notacaoPgn shouldBe "0-1"
        }

        @Test
        fun `deve empatar por acordo`() {
            encerrar(nova, Encerramento.EmpateCombinado).valorOuNull()?.resultado shouldBe
                ResultadoPartida.Empate(MotivoEmpate.ACORDO)
        }

        @Test
        fun `deve aceitar o pedido de empate so quando a regra permite`() {
            // Duas idas e voltas dos cavalos: a posição inicial aparece pela terceira vez
            val repetida = jogarTudo(nova, "g1f3", "g8f6", "f3g1", "f6g8", "g1f3", "g8f6", "f3g1", "f6g8")
            val pedido = Encerramento.Reivindicar(Reivindicacao.REPETICAO_TRIPLA)

            encerrar(repetida, pedido).valorOuNull()?.resultado shouldBe
                ResultadoPartida.Empate(MotivoEmpate.REPETICAO_TRIPLA)
            encerrar(nova, pedido).erroOuNull() shouldBe ErroPartida.EmpateIndisponivel(Reivindicacao.REPETICAO_TRIPLA)
        }

        @Test
        fun `nao deve encerrar partida ja encerrada`() {
            val abandonada = requireNotNull(encerrar(nova, Encerramento.Abandonar(Cor.PRETA)).valorOuNull())

            encerrar(abandonada, Encerramento.EmpateCombinado) shouldBe Resultado.Falha(ErroPartida.PartidaEncerrada)
        }

        @Test
        fun `deve reabrir ao desfazer depois de um abandono`() {
            val jogada = jogarTudo(nova, "e2e4")
            val abandonada = requireNotNull(encerrar(jogada, Encerramento.Abandonar(Cor.PRETA)).valorOuNull())

            requireNotNull(desfazer(abandonada).valorOuNull()).resultado.shouldBeNull()
        }
    }

    @Test
    fun `deve recalcular o estado do zero a partir do historico`() {
        val jogada = jogarTudo(nova, "e2e4", "c7c5")

        EstadoPartida.doHistorico(Posicao.inicial(), jogada.lances) shouldBe jogada
        San.escrever(jogada.posicoes[1], jogada.lances[1]) shouldBe "c5"
    }
}

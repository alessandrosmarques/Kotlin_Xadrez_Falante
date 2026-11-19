package io.github.alessandrosmarques.xadrezbruxo.dominio.dica

import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Alerta
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test

/**
 * O caso de uso da dica (passo 41) com o `balanceamento.json` do app e o motor falso: quem
 * aconselha, o que é pedido ao motor pelo nível, a peça mais sábia sem escolha e a falha do motor.
 */
class PedirDicaTest {
    private val personalidade =
        requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).personalidade
    private val motor = MotorDeDicasFalso()
    private val pedirDica =
        PedirDica(motor, personalidade, requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()))

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun xp(vararg valores: Pair<String, Int>) =
        XpDoExercito(IdPersonagem.TODOS.associateWith { 0 } + valores.associate { (c, v) -> id(c) to v })

    private fun confianca(vararg valores: Pair<String, Int>) =
        ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 60 } + valores.associate { (c, v) -> id(c) to v })

    private fun jogar(vararg ucis: String): EstadoPartida {
        var estado = EstadoPartida.doHistorico(semente = 7L)
        for (uci in ucis) {
            val lance = GeradorLegal.lances(estado.posicao).single { it.uci == uci }
            estado = EstadoPartida.doHistorico(estado.inicial, estado.lances + lance, estado.semente)
        }
        return estado
    }

    @Test
    fun `nivel 1 deve pedir e sugerir so o lance da peca tocada`() =
        runBlocking<Unit> {
            val dica = pedirDica(jogar(), casa("g1"), xp(), confianca()).valorOuNull()

            dica?.quem shouldBe id("cavalo-g1")
            dica?.nivel?.nivel shouldBe 1
            dica?.lance?.origem shouldBe casa("g1")
            motor.pedidos
                .single()
                .lancesProcurados
                .map { it.uci }
                .toSet() shouldBe setOf("g1f3", "g1h3")
            motor.pedidos.single().profundidade shouldBe 1
        }

    @Test
    fun `nivel 5 deve pedir tudo com tres linhas e mostrar o plano`() =
        runBlocking<Unit> {
            val dica = pedirDica(jogar(), casa("g1"), xp("cavalo-g1" to 1_500), confianca()).valorOuNull()

            dica?.nivel?.nivel shouldBe 5
            motor.pedidos.single().lancesProcurados shouldBe emptyList()
            motor.pedidos.single().multipv shouldBe 3
            motor.pedidos.single().profundidade shouldBe 16
            dica?.alternativas?.size shouldBe 2
            dica?.plano?.isNotEmpty() shouldBe true
        }

    @Test
    fun `deve achar a peca pelo exercito de quem joga, com as pretas na casa espelhada`() =
        runBlocking<Unit> {
            val dica = pedirDica(jogar("e2e4"), casa("b8"), xp(), confianca()).valorOuNull()

            dica?.quem shouldBe id("cavalo-b1")
            dica?.lance?.origem shouldBe casa("b8")
        }

    @Test
    fun `deve recusar casa vazia, peca do adversario e partida encerrada`() =
        runBlocking<Unit> {
            val inicio = jogar()
            val encerrada = requireNotNull(EncerrarPartida()(inicio, Encerramento.Abandonar(Cor.BRANCA)).valorOuNull())

            pedirDica(inicio, casa("e4"), xp(), confianca()).erroOuNull() shouldBe ErroDaDica.SemPeca
            pedirDica(inicio, casa("e7"), xp(), confianca()).erroOuNull() shouldBe ErroDaDica.SemPeca
            pedirDica(encerrada, null, xp(), confianca()).erroOuNull() shouldBe ErroDaDica.PartidaEncerrada
            motor.pedidos shouldBe emptyList()
        }

    /** Sem peça escolhida, quem aconselha é a mais sábia; no empate, a mais confiante; depois, o rei. */
    @Test
    fun `sem peca escolhida deve aconselhar a peca mais sabia`() =
        runBlocking<Unit> {
            val estado = jogar()

            val sabia = pedirDica(estado, null, xp("bispo-f1" to 300, "torre-a1" to 120), confianca()).valorOuNull()
            val confiante = pedirDica(estado, null, xp(), confianca("peao-d2" to 80)).valorOuNull()
            val ninguemSeDestaca = pedirDica(estado, null, xp(), confianca()).valorOuNull()

            sabia?.quem shouldBe id("bispo-f1")
            confiante?.quem shouldBe id("peao-d2")
            ninguemSeDestaca?.quem shouldBe id("rei-e1")
        }

    @Test
    fun `deve dar a dica so com os alertas quando o motor falha`() =
        runBlocking<Unit> {
            motor.falha = FalhaDoMotor.NaoRespondeu
            // O peão de b2 está atacado pela torre de b8 e sem defesa
            val estado =
                EstadoPartida.doHistorico(
                    (Fen.ler("1r4k1/8/8/8/8/8/1P6/6K1 w - - 0 1") as Resultado.Sucesso).valor,
                )

            val dica = pedirDica(estado, null, xp("peao-b2" to 300), confianca()).valorOuNull()

            dica?.quem shouldBe id("peao-b2")
            dica?.lance.shouldBeNull()
            dica?.alertas shouldBe listOf(Alerta.PecaAmeacada(casa("b2")))
        }

    @Test
    fun `deve oferecer dica sozinha mais vezes na peca leal e nunca na desconfiada`() {
        fun proporcao(valor: Int) =
            (0L until 2_000L).count { semente ->
                val estado = EstadoPartida.doHistorico(semente = semente)
                pedirDica.ofereceSozinha(estado, casa("g1"), confianca("cavalo-g1" to valor))
            } / 2_000.0

        // Com o resto do exército em 60, a moral puxa: ce do cavalo em 100 é 0,7 × 100 + 0,3 × ~61
        proporcao(100) shouldBe (0.3 plusOrMinus 0.04)
        proporcao(60) shouldBe (0.1 plusOrMinus 0.03)
        proporcao(0) shouldBe 0.0
        pedirDica.ofereceSozinha(jogar(), casa("e4"), confianca()) shouldBe false
    }
}

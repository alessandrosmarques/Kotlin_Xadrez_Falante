package io.github.alessandrosmarques.xadrezbruxo.personalidade.partida

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.escadaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.regrasDeConfiancaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.tabelaDeXpDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.math.roundToInt

/**
 * O resumo da partida (passo 44, RF-28): bate com o estado que a partida produz (os mesmos
 * eventos), mostra quem subiu de nível e escolhe quem fala no fim.
 */
class ResumoDaPartidaTest {
    private val balanceamento =
        BalanceamentoDaPersonalidade(regrasDeConfiancaDoDoc05(), escadaDoDoc05(), tabelaDeXpDoDoc05())
    private val modelo = ModeloDaPartida(balanceamento)
    private val inicio = modelo.exercitoNovo()
    private val inicial = Posicao.inicial()

    // Mate do pastor: as brancas vencem com a dama, que captura o peão f7
    private val pastor = lances("e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "h5f7")
    private val analises =
        listOf(
            Registro.LanceAnalisado(0, 30, 25),
            Registro.LanceAnalisado(4, 40, -200),
            Registro.LanceAnalisado(6, 900, 900),
        )

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun lances(vararg ucis: String): List<Lance> {
        var atual = inicial
        return ucis.map { uci ->
            GeradorLegal.lances(atual).single { it.uci == uci }.also { atual = atual.aplicar(it) }
        }
    }

    @Test
    fun `deve bater com a confianca e o XP do estado no fim da partida`() {
        val fim = modelo.estado(inicio, Cor.BRANCA, inicial, pastor, analises, Desfecho.VITORIA)

        val resumo = modelo.resumo(inicio, Cor.BRANCA, inicial, pastor, analises, Desfecho.VITORIA)

        resumo.pecas.map { it.id } shouldContainExactlyInAnyOrder IdPersonagem.TODOS
        resumo.pecas.forEach { peca ->
            peca.confiancaAntes shouldBe inicio.confianca.de(peca.id)
            peca.confiancaDepois shouldBe fim.confianca.de(peca.id)
            peca.xpAntes shouldBe 0
            peca.xpGanho shouldBe fim.xp.de(peca.id)
            peca.sobreviveu shouldBe (peca.id in fim.vivas)
        }
        val confiancas = ModeloDeConfianca(balanceamento.confianca)
        resumo.moralAntes shouldBe 60
        resumo.moralDepois shouldBe confiancas.moral(fim.confianca, fim.vivas).roundToInt()
        resumo.desfecho shouldBe Desfecho.VITORIA
    }

    @Test
    fun `deve mostrar a perda de quem foi capturado`() {
        val resumo = modelo.resumo(inicio, Cor.PRETA, inicial, pastor, emptyList(), Desfecho.DERROTA)

        val capturado = resumo.pecas.single { it.id == id("peao-f2") }
        capturado.sobreviveu shouldBe false
        // Participar 5 e ser capturado 8 (doc 05 §3.3)
        capturado.xpGanho shouldBe 5 + 8
        resumo.moralDepois shouldBe 55
        resumo.variacaoDaMoral shouldBe -5
        resumo.fala.situacao shouldBe SituacaoDoEncerramento.DERROTA
    }

    @Test
    fun `deve por quem subiu de nivel primeiro e dar a fala a ele`() {
        // O bispo f1 começa a 5 XP do nível 2 (100): participar já basta
        val quase = inicio.copy(xp = XpDoExercito(inicio.xp.valores + (id("bispo-f1") to 95)))

        val resumo = modelo.resumo(quase, Cor.BRANCA, inicial, pastor, analises, Desfecho.VITORIA)

        resumo.pecas.first().id shouldBe id("bispo-f1")
        resumo.subidas.map { it.id } shouldBe listOf(id("bispo-f1"))
        resumo.subidas.single().nivelAntes shouldBe 1
        resumo.subidas.single().nivelDepois shouldBe 2
        resumo.fala shouldBe FalaDeEncerramento(id("bispo-f1"), SituacaoDoEncerramento.SUBIU_NIVEL, 2)
    }

    @Test
    fun `deve dar a fala do resultado a quem mais ganhou XP quando ninguem sobe`() {
        val vitoria = modelo.resumo(inicio, Cor.BRANCA, inicial, pastor, analises, Desfecho.VITORIA)
        val empate = modelo.resumo(inicio, Cor.BRANCA, inicial, pastor, analises, Desfecho.EMPATE)
        val abandono = modelo.resumo(inicio, Cor.BRANCA, inicial, pastor, analises, Desfecho.ABANDONO)

        // A dama jogou duas vezes, capturou e deu mate
        vitoria.fala shouldBe FalaDeEncerramento(id("dama-d1"), SituacaoDoEncerramento.VITORIA, 1)
        vitoria.pecas.zipWithNext().forEach { (a, b) -> (a.xpGanho >= b.xpGanho) shouldBe true }
        empate.fala.situacao shouldBe SituacaoDoEncerramento.EMPATE
        abandono.fala.situacao shouldBe SituacaoDoEncerramento.DERROTA
    }

    @Test
    fun `deve partir da confianca guardada e nao da inicial`() {
        val guardado = inicio.copy(confianca = ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 30 }))

        val resumo = modelo.resumo(guardado, Cor.BRANCA, inicial, pastor, emptyList(), Desfecho.VITORIA)

        resumo.moralAntes shouldBe 30
        resumo.pecas.forEach { it.confiancaAntes shouldBe 30 }
        resumo.pecas.single { it.id == id("torre-a1") }.variacaoDeConfianca shouldBe 10
    }
}

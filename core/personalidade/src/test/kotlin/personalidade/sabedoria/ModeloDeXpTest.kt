package io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.escadaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.tabelaDeXpDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import kotlin.random.Random

/**
 * XP e sabedoria (passo 40, doc 05 §3): a tabela de XP, os níveis, o XP lido de partidas reais,
 * a subida de nível entre partidas e as curvas de quantas partidas levam a cada nível.
 */
class ModeloDeXpTest {
    private val modelo = ModeloDeXp(tabelaDeXpDoDoc05(), escadaDoDoc05())

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun posicao(fen: String): Posicao = (Fen.ler(fen) as Resultado.Sucesso).valor

    private fun lances(
        inicial: Posicao,
        vararg ucis: String,
    ): List<Lance> {
        var atual = inicial
        return ucis.map { uci ->
            GeradorLegal.lances(atual).single { it.uci == uci }.also { atual = atual.aplicar(it) }
        }
    }

    /** O XP de cada personagem da [cor] numa partida, do início ao fim. */
    private fun xpDaPartida(
        inicial: Posicao,
        jogados: List<Lance>,
        cor: Cor,
        desfecho: Desfecho? = null,
        dicas: List<IdPersonagem> = emptyList(),
    ): Map<IdPersonagem, Int> =
        modelo.encerrar(XpDoExercito.novo(), modelo.eventosDaPartida(inicial, jogados, cor, dicas, desfecho)).ganho

    private val dama = id("dama-d1")

    /** Doc 05 §3.3, linha a linha. */
    @TestFactory
    fun `deve reproduzir a tabela de XP`() =
        listOf(
            EventoDeXp.Participou(dama) to 5,
            EventoDeXp.FezLance(dama) to 2,
            EventoDeXp.Capturou(dama, TipoPeca.PEAO) to 3,
            EventoDeXp.Capturou(dama, TipoPeca.CAVALO) to 9,
            EventoDeXp.Capturou(dama, TipoPeca.BISPO) to 9,
            EventoDeXp.Capturou(dama, TipoPeca.TORRE) to 15,
            EventoDeXp.Capturou(dama, TipoPeca.DAMA) to 27,
            EventoDeXp.DeuXeque(dama) to 5,
            EventoDeXp.DeuXequeMate(dama) to 30,
            EventoDeXp.TeveDicaSeguida(dama) to 6,
            EventoDeXp.FoiCapturada(dama) to 8,
            EventoDeXp.Sobreviveu(dama) to 15,
            EventoDeXp.Bonus(dama, Desfecho.VITORIA) to 20,
            EventoDeXp.Bonus(dama, Desfecho.EMPATE) to 8,
            EventoDeXp.Bonus(dama, Desfecho.DERROTA) to 0,
            EventoDeXp.Bonus(dama, Desfecho.ABANDONO) to 0,
            EventoDeXp.FoiPromovida(id("peao-a2")) to 25,
        ).map { (evento, xp) -> DynamicTest.dynamicTest("$evento → $xp") { modelo.ganho(evento) shouldBe xp } }

    /** Doc 05 §3.1: Aprendiz 0, Iniciado 100, Adepto 300, Mago 700, Arquimago 1500. */
    @TestFactory
    fun `deve reproduzir a tabela de niveis`() =
        listOf(
            0 to 1,
            99 to 1,
            100 to 2,
            299 to 2,
            300 to 3,
            699 to 3,
            700 to 4,
            1_499 to 4,
            1_500 to 5,
            100_000 to 5,
        ).map { (xp, nivel) ->
            DynamicTest.dynamicTest("$xp XP → nível $nivel") { modelo.nivel(xp).nivel shouldBe nivel }
        }

    @Test
    fun `deve ler o XP do mate pastor dos dois lados`() {
        // Dado: e4 e5 Bc4 Cc6 Dh5 Cf6 Dxf7#
        val inicial = Posicao.inicial()
        val jogados = lances(inicial, "e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "h5f7")

        // Quando
        val brancas = xpDaPartida(inicial, jogados, Cor.BRANCA, Desfecho.VITORIA)
        val pretas = xpDaPartida(inicial, jogados, Cor.PRETA, Desfecho.DERROTA)

        // Então: participar 5, lances 2 cada, captura de peão 3, mate 30, sobreviver 15, vitória 20
        brancas[dama] shouldBe 5 + 2 * 2 + 3 + 30 + 15 + 20
        brancas[id("peao-e2")] shouldBe 5 + 2 + 15 + 20
        brancas[id("bispo-f1")] shouldBe 5 + 2 + 15 + 20
        brancas[id("torre-a1")] shouldBe 5 + 15 + 20
        brancas.size shouldBe 16
        // O peão de f7 é o personagem peao-f2 das pretas: foi capturado, aprende e não sobrevive
        pretas[id("peao-f2")] shouldBe 5 + 2 * 0 + 8
        pretas[id("cavalo-b1")] shouldBe 5 + 2 + 15
        pretas[id("peao-e2")] shouldBe 5 + 2 + 15
        pretas[id("rei-e1")] shouldBe 5 + 15
    }

    @Test
    fun `deve dar XP ao peao promovido que segue o mesmo personagem e da xeque`() {
        // Dado: o peão de a2 corre, vira dama e dá xeque em a7
        val inicial = posicao("4k3/8/8/8/8/8/P7/4K3 w - - 0 1")
        val jogados =
            lances(inicial, "a2a4", "e8d7", "a4a5", "d7e7", "a5a6", "e7d7", "a6a7", "d7e7", "a7a8q", "e7f7", "a8a7")

        // Quando
        val xp = xpDaPartida(inicial, jogados, Cor.BRANCA)

        // Então: participar 5, 6 lances, promoção 25, xeque 5; sem sobreviver nem bônus (não acabou)
        xp[id("peao-a2")] shouldBe 5 + 6 * 2 + 25 + 5
        xp[id("rei-e1")] shouldBe 5
        xp.keys shouldBe setOf(id("peao-a2"), id("rei-e1"))
    }

    @Test
    fun `deve contar a captura en passant e o peao que caiu`() {
        val inicial = Posicao.inicial()
        val jogados = lances(inicial, "e2e4", "a7a6", "e4e5", "d7d5", "e5d6")

        val eventosBrancas = modelo.eventosDaPartida(inicial, jogados, Cor.BRANCA)
        val eventosPretas = modelo.eventosDaPartida(inicial, jogados, Cor.PRETA)

        eventosBrancas.filterIsInstance<EventoDeXp.Capturou>() shouldBe
            listOf(EventoDeXp.Capturou(id("peao-e2"), TipoPeca.PEAO))
        eventosPretas.filterIsInstance<EventoDeXp.FoiCapturada>() shouldBe
            listOf(EventoDeXp.FoiCapturada(id("peao-d2")))
    }

    @Test
    fun `deve dar o lance do roque so ao rei e contar a dica seguida`() {
        val inicial = posicao("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val jogados = lances(inicial, "e1g1")

        val eventos =
            modelo.eventosDaPartida(
                inicial,
                jogados,
                Cor.BRANCA,
                dicasSeguidas = listOf(id("torre-h1"), id("torre-h1")),
            )

        eventos.filterIsInstance<EventoDeXp.FezLance>() shouldBe listOf(EventoDeXp.FezLance(id("rei-e1")))
        eventos.filterIsInstance<EventoDeXp.TeveDicaSeguida>().size shouldBe 2
        xpDaPartida(inicial, jogados, Cor.BRANCA, dicas = listOf(id("torre-h1")))[id("torre-h1")] shouldBe 5 + 6
    }

    @Test
    fun `deve dar o bonus de empate e nada de bonus na derrota`() {
        val inicial = Posicao.inicial()
        val jogados = lances(inicial, "g1f3")

        xpDaPartida(inicial, jogados, Cor.BRANCA, Desfecho.EMPATE)[id("cavalo-g1")] shouldBe 5 + 2 + 15 + 8
        xpDaPartida(inicial, jogados, Cor.BRANCA, Desfecho.ABANDONO)[id("cavalo-g1")] shouldBe 5 + 2 + 15
    }

    @Test
    fun `deve subir de nivel ao fim da partida, inclusive pulando niveis`() {
        // Dado: o rei a 1 XP do Iniciado, a dama em 90 e a torre longe do próximo nível
        val antes =
            XpDoExercito(
                IdPersonagem.TODOS.associateWith { 0 } + mapOf(id("rei-e1") to 99, dama to 90, id("torre-a1") to 1_400),
            )
        val eventos =
            listOf(EventoDeXp.FezLance(id("rei-e1")), EventoDeXp.Participou(id("torre-a1"))) +
                List(8) { EventoDeXp.DeuXequeMate(dama) }

        // Quando
        val fim = modelo.encerrar(antes, eventos)

        // Então: rei 99 → 101 (1 → 2); dama 90 → 330 pula de Aprendiz para Adepto (1 → 3); torre fica no 4
        fim.xp.de(id("rei-e1")) shouldBe 101
        fim.xp.de(dama) shouldBe 330
        fim.xp.de(id("torre-a1")) shouldBe 1_405
        fim.ganho shouldBe mapOf(id("rei-e1") to 2, dama to 240, id("torre-a1") to 5)
        fim.subidas.map { Triple(it.peca, it.de.nivel, it.para.nivel) } shouldContainExactlyInAnyOrder
            listOf(Triple(id("rei-e1"), 1, 2), Triple(dama, 1, 3))
    }

    @Test
    fun `nao deve subir de nivel sem cruzar o minimo`() {
        val antes = XpDoExercito(IdPersonagem.TODOS.associateWith { 100 })

        val fim = modelo.encerrar(antes, List(99) { EventoDeXp.FezLance(dama) })

        fim.xp.de(dama) shouldBe 298
        fim.subidas shouldBe emptyList()
        modelo
            .encerrar(fim.xp, listOf(EventoDeXp.FezLance(dama)))
            .subidas
            .single()
            .para.id shouldBe "adepto"
    }

    /**
     * Curvas de XP (critério do passo 40): quantas partidas cada perfil de peça leva até cada
     * nível, com o ganho típico de uma partida. Mudou a tabela de XP ou a escada? Este teste mostra
     * o novo ritmo de progressão, e a mudança precisa ser consciente (doc 05 §3).
     */
    @TestFactory
    fun `deve reproduzir as curvas de XP`() =
        listOf(
            // Peça ativa numa vitória: participar, 10 lances, captura um cavalo, sobrevive, vitória
            "peça ativa vencendo" to (5 + 10 * 2 + 9 + 15 + 20 to listOf(2, 5, 11, 22)),
            // Peça ativa num empate: participar, 8 lances, sobrevive, empate
            "peça ativa empatando" to (5 + 8 * 2 + 15 + 8 to listOf(3, 7, 16, 35)),
            // Peão que fica parado e perde: participar e sobreviver
            "peão parado perdendo" to (5 + 15 to listOf(5, 15, 35, 75)),
            // Peão que avança 3 casas e cai: participar, 3 lances, capturado
            "peão que cai" to (5 + 3 * 2 + 8 to listOf(6, 16, 37, 79)),
        ).map { (perfil, caso) ->
            val (porPartida, partidasParaNivel) = caso
            DynamicTest.dynamicTest("$perfil ($porPartida XP por partida)") {
                val curva = curva(porPartida)

                listOf(2, 3, 4, 5).map { nivel -> curva.indexOfFirst { it >= nivel } } shouldBe partidasParaNivel
            }
        }

    /** O nível depois de cada partida (índice = partidas jogadas), até 100 partidas. */
    private fun curva(porPartida: Int): List<Int> =
        (0..100).map { partidas -> modelo.nivel(partidas * porPartida).nivel }

    @Test
    fun `nunca deve diminuir o XP nem o nivel em partidas sorteadas com semente`() {
        val sorteio = Random(40)
        var xp = XpDoExercito.novo()
        repeat(200) {
            val eventos = List(sorteio.nextInt(0, 30)) { EventoDeXp.FezLance(IdPersonagem.TODOS.random(sorteio)) }
            val fim = modelo.encerrar(xp, eventos)

            IdPersonagem.TODOS.forEach { (fim.xp.de(it) >= xp.de(it)) shouldBe true }
            fim.subidas.all { it.para.nivel > it.de.nivel } shouldBe true
            xp = fim.xp
        }
    }
}

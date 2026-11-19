package io.github.alessandrosmarques.xadrezbruxo.personalidade.partida

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.escadaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.regrasDeConfiancaDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.tabelaDeXpDoDoc05
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * A personalidade numa partida (passo 42): os eventos do doc 05 §2.3 lidos dos lances e dos
 * registros, o XP, o fim, a regressão para a próxima partida e o limite de recusas.
 */
class ModeloDaPartidaTest {
    private val modelo =
        ModeloDaPartida(BalanceamentoDaPersonalidade(regrasDeConfiancaDoDoc05(), escadaDoDoc05(), tabelaDeXpDoDoc05()))
    private val inicio = modelo.exercitoNovo()
    private val inicial = Posicao.inicial()

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun lances(vararg ucis: String): List<Lance> {
        var atual = inicial
        return ucis.map { uci ->
            GeradorLegal.lances(atual).single { it.uci == uci }.also { atual = atual.aplicar(it) }
        }
    }

    private fun brancas(
        lances: List<Lance>,
        registros: List<Registro>,
        desfecho: Desfecho? = null,
    ) = modelo.estado(inicio, Cor.BRANCA, inicial, lances, registros, desfecho)

    @Test
    fun `deve mudar a confianca da peca movida pela qualidade do lance`() {
        val jogados = lances("e2e4")

        val bom = brancas(jogados, listOf(Registro.LanceAnalisado(0, 30, 25)))
        val capivarada = brancas(jogados, listOf(Registro.LanceAnalisado(0, 30, -500)))

        bom.confianca.de(id("peao-e2")) shouldBe 63
        bom.confianca.de(id("rei-e1")) shouldBe 60
        capivarada.confianca.de(id("peao-e2")) shouldBe 50
        capivarada.confianca.de(id("rei-e1")) shouldBe 58
    }

    @Test
    fun `deve dar confianca e XP a quem deu a dica seguida`() {
        val estado = brancas(lances("e2e4"), listOf(Registro.DicaMostrada(0, id("cavalo-g1"), "e2e4")))

        estado.confianca.de(id("cavalo-g1")) shouldBe 64
        estado.dicasSeguidas shouldBe listOf(id("cavalo-g1"))
        // Participar 5 e dica seguida 6; o cavalo não jogou
        estado.xp.de(id("cavalo-g1")) shouldBe 11
    }

    @Test
    fun `deve tirar confianca de quem deu a dica ignorada so quando o lance foi bem pior`() {
        val jogados = lances("e2e4")
        val dica = Registro.DicaMostrada(0, id("cavalo-g1"), "g1f3")

        // CPL 130 contra 10 da dica: 120 pior → −6; o peão leva −5 pelo erro
        val pior = brancas(jogados, listOf(dica, Registro.LanceAnalisado(0, 30, -100), Registro.DicaAvaliada(0, 10)))
        // CPL 10 contra 5: tão bom quanto → +1 de respeito
        val igual = brancas(jogados, listOf(dica, Registro.LanceAnalisado(0, 30, 20), Registro.DicaAvaliada(0, 5)))
        // Sem a avaliação do lance da dica, não dá para comparar: nada
        val semDados = brancas(jogados, listOf(dica, Registro.LanceAnalisado(0, 30, 20)))

        pior.confianca.de(id("cavalo-g1")) shouldBe 54
        pior.confianca.de(id("peao-e2")) shouldBe 55
        igual.confianca.de(id("cavalo-g1")) shouldBe 61
        semDados.confianca.de(id("cavalo-g1")) shouldBe 60
        pior.dicasSeguidas shouldBe emptyList()
    }

    @Test
    fun `deve abalar as vizinhas quando a dama e entregue a toa`() {
        // Dado: Dxe5+?? Cxe5 — a dama (dama-d1) cai em e5 no lance 5; a janela fecha no lance 7
        val jogados = lances("e2e4", "e7e5", "d1h5", "b8c6", "h5e5", "c6e5", "d2d3", "d7d6", "g1f3")
        val analises =
            listOf(
                Registro.LanceAnalisado(4, 40, 40),
                Registro.LanceAnalisado(6, -850, -850),
            )
        val depoisDaJanela = Registro.LanceAnalisado(8, -860, -860)

        // Quando: com e sem a avaliação de 2 lances depois da captura
        val semSaber = brancas(jogados, analises)
        val comSaber = brancas(jogados, analises + depoisDaJanela)

        // Então: queda de 900 sem material de volta; a até 2 casas de e5 (d3, e4) −6, as demais −2
        val diferenca = IdPersonagem.TODOS.associateWith { comSaber.confianca.de(it) - semSaber.confianca.de(it) }
        diferenca.getValue(id("peao-d2")) shouldBe -6
        diferenca.getValue(id("peao-e2")) shouldBe -6
        diferenca.getValue(id("peao-a2")) shouldBe -2
        // A dama já saiu do tabuleiro; o cavalo ganha +3 pelo lance 8 (CPL 0)
        diferenca.getValue(id("dama-d1")) shouldBe 0
        diferenca.getValue(id("cavalo-g1")) shouldBe -2 + 3
    }

    @Test
    fun `deve animar todas quando a peca capturada nao custou nada`() {
        // e4 d5 exd5 Dxd5: o peão de e2 cai em d5; a avaliação não piora
        val jogados = lances("e2e4", "d7d5", "e4d5", "d8d5", "b1c3", "d5a5", "g1f3")
        val analises = listOf(Registro.LanceAnalisado(2, 20, 20), Registro.LanceAnalisado(4, 30, 30))

        val semSaber = brancas(jogados, analises)
        val comSaber = brancas(jogados, analises + Registro.LanceAnalisado(6, 30, 30))

        // O sacrifício com propósito dá +1 a todas as vivas; o cavalo de g1 ainda ganha +3 pelo lance
        comSaber.confianca.de(id("rei-e1")) - semSaber.confianca.de(id("rei-e1")) shouldBe 1
        comSaber.confianca.de(id("peao-e2")) - semSaber.confianca.de(id("peao-e2")) shouldBe 0
        comSaber.confianca.de(id("cavalo-g1")) - semSaber.confianca.de(id("cavalo-g1")) shouldBe 1 + 3
    }

    @Test
    fun `deve aplicar o fim da partida na confianca e no XP`() {
        val jogados = lances("e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "h5f7")

        val vitoria = brancas(jogados, emptyList(), Desfecho.VITORIA)
        val pretas = modelo.estado(inicio, Cor.PRETA, inicial, jogados, emptyList(), Desfecho.DERROTA)

        vitoria.confianca.de(id("torre-a1")) shouldBe 70
        // Participar 5, sobreviver 15 e vitória 20
        vitoria.xp.de(id("torre-a1")) shouldBe 40
        vitoria.xpNoInicio.de(id("torre-a1")) shouldBe 0
        pretas.confianca.de(id("rei-e1")) shouldBe 55
        pretas.vivas.containsKey(id("peao-f2")) shouldBe false
    }

    @Test
    fun `deve regredir a confianca e guardar o XP para a proxima partida`() {
        val fim = brancas(lances("e2e4"), listOf(Registro.LanceAnalisado(0, 30, -500)), Desfecho.DERROTA)

        val proxima = modelo.paraAProxima(fim)

        // Peão: 60 − 10 − 5 = 45 → 45 + 0,2 × 15 = 48; os outros: 60 − 2 − 5 = 53 → 54,4 → 54
        proxima.confianca.de(id("peao-e2")) shouldBe 48
        proxima.confianca.de(id("rei-e1")) shouldBe 54
        proxima.xp shouldBe fim.xp
    }

    @Test
    fun `deve contar os lances do jogador desde a ultima recusa`() {
        val registros = listOf(Registro.Recusa(4, id("cavalo-g1")), Registro.Recusa(0, id("rei-e1")))

        modelo.lancesDesdeAUltimaRecusa(registros, 4) shouldBe 0
        modelo.lancesDesdeAUltimaRecusa(registros, 6) shouldBe 1
        modelo.lancesDesdeAUltimaRecusa(registros, 10) shouldBe 3
        modelo.lancesDesdeAUltimaRecusa(registros, 2) shouldBe 1
        modelo.lancesDesdeAUltimaRecusa(emptyList(), 8) shouldBe null
    }

    @Test
    fun `deve dar o mesmo estado ao refazer pelo historico com menos lances`() {
        val jogados = lances("e2e4", "e7e5", "g1f3", "b8c6")
        val registros =
            listOf(
                Registro.LanceAnalisado(0, 30, 25),
                Registro.DicaMostrada(2, id("bispo-f1"), "g1f3"),
                Registro.LanceAnalisado(2, 30, -150),
            )

        val completo = brancas(jogados, registros)
        val desfeito = brancas(jogados.take(2), registros.filter { it.ply < 2 })
        val refeito = brancas(jogados, registros)

        refeito shouldBe completo
        desfeito.confianca.de(id("bispo-f1")) shouldBe 60
        // O bispo aconselhou o lance jogado (+4); o erro dele pesa no cavalo que jogou (−5)
        completo.confianca.de(id("bispo-f1")) shouldBe 64
        completo.confianca.de(id("cavalo-g1")) shouldBe 55
    }
}

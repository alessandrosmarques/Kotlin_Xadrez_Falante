package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Boca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Pose
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Sobrancelha
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.CasaTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.Deslocamento
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ConversaoTabuleiroTest {
    private fun posicao(fen: String) = requireNotNull(Fen.ler(fen).valorOuNull())

    private fun lance(
        posicao: Posicao,
        uci: String,
    ) = GeradorLegal.lances(posicao).single { it.uci == uci }

    private fun casa(nome: String) = CasaTabuleiro("abcdefgh".indexOf(nome[0]), nome[1].digitToInt() - 1)

    @Test
    fun `deve deslizar so a peca que andou num lance simples`() {
        val inicial = Posicao.inicial()

        val movimento = movimentoDe(inicial, lance(inicial, "g1f3"), porArrasto = false, numero = 1)

        movimento.deslocamentos shouldBe listOf(Deslocamento(casa("g1"), casa("f3")))
        movimento.capturada.shouldBeNull()
        movimento.numero shouldBe 1
    }

    @Test
    fun `nao deve deslizar de novo a peca que veio arrastada`() {
        val inicial = Posicao.inicial()

        val movimento = movimentoDe(inicial, lance(inicial, "e2e4"), porArrasto = true, numero = 2)

        movimento.deslocamentos.single().deslizar shouldBe false
    }

    @Test
    fun `deve derrubar a peca do destino na captura`() {
        // Cxe5 no wireframe da partida
        val antes = posicao("r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")

        val capturada = movimentoDe(antes, lance(antes, "f3e5"), porArrasto = false, numero = 1).capturada

        capturada?.figura shouldBe FiguraPeca.PEAO
        capturada?.lado shouldBe LadoPeca.PRETO
        capturada?.let { casa("e5") shouldBe CasaTabuleiro(it.coluna, it.fileira) }
    }

    @Test
    fun `deve derrubar o peao ao lado no en passant`() {
        val antes = posicao("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2")

        val capturada = movimentoDe(antes, lance(antes, "e5d6"), porArrasto = false, numero = 1).capturada

        capturada?.let { CasaTabuleiro(it.coluna, it.fileira) } shouldBe casa("d5")
    }

    @Test
    fun `deve levar a torre junto nos dois roques`() {
        val antes = posicao("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val pretas = posicao("r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1")

        movimentoDe(antes, lance(antes, "e1g1"), porArrasto = false, numero = 1).deslocamentos shouldBe
            listOf(Deslocamento(casa("e1"), casa("g1")), Deslocamento(casa("h1"), casa("f1")))
        movimentoDe(pretas, lance(pretas, "e8c8"), porArrasto = true, numero = 1).deslocamentos shouldBe
            listOf(Deslocamento(casa("e8"), casa("c8"), deslizar = false), Deslocamento(casa("a8"), casa("d8")))
    }

    @Test
    fun `deve vestir so as pecas com skin, e a capturada cai com a dela`() {
        // Cxe5 com o peão de e5 vestido de Bruxaria (passo 56)
        val antes = posicao("r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")
        val skins = mapOf(Casa.de(4, 4) to SkinDaPeca.BRUXARIA)

        val pecas = pecasDaPosicao(antes, skins = skins)
        val capturada = movimentoDe(antes, lance(antes, "f3e5"), porArrasto = false, numero = 1, skins).capturada

        pecas.filter { it.skin == SkinPeca.BRUXARIA }.map { CasaTabuleiro(it.coluna, it.fileira) } shouldBe
            listOf(casa("e5"))
        capturada?.skin shouldBe SkinPeca.BRUXARIA
    }

    @Test
    fun `deve desenhar o rosto da personalidade e o do wireframe nas outras pecas`() {
        // O aventureiro olha para a frente: para cima se está embaixo, para baixo se está em cima
        val aventureiro = ExpressaoBase("nenhuma", "sorriso", "baixo", "frente", palpebra = false, suor = false)
        val bravo = ExpressaoBase("bravo", "careta", "cintura", "centro", palpebra = false, suor = true)
        val inicial = Posicao.inicial()

        val pecas = pecasDaPosicao(inicial, mapOf(Casa.de(1, 0) to aventureiro, Casa.de(4, 0) to bravo))
        val giradas = pecasDaPosicao(inicial, mapOf(Casa.de(1, 0) to aventureiro), girado = true)

        pecas.single { it.coluna == 1 && it.fileira == 0 }.expressao.olharY shouldBe -0.6f
        giradas.single { it.coluna == 1 && it.fileira == 0 }.expressao.olharY shouldBe 0.6f
        pecas.single { it.coluna == 4 && it.fileira == 0 }.expressao shouldBe
            Expressao(sobrancelha = Sobrancelha.BRAVO, boca = Boca.CARETA, pose = Pose.CINTURA, suor = true)
        pecas.single { it.coluna == 3 && it.fileira == 7 }.expressao shouldBe
            Expressao.doWireframe(FiguraPeca.DAMA, LadoPeca.PRETO)
    }

    @Test
    fun `deve converter todo codigo do catalogo para o desenho`() {
        ExpressaoBase.SOBRANCELHAS.forEach {
            ExpressaoBase(
                it,
                "sorriso",
                "baixo",
                "centro",
                false,
                false,
            ).paraDesenho(true)
        }
        ExpressaoBase.BOCAS.forEach { ExpressaoBase("nenhuma", it, "baixo", "centro", false, false).paraDesenho(true) }
        ExpressaoBase.POSES.forEach {
            ExpressaoBase(
                "nenhuma",
                "sorriso",
                it,
                "centro",
                false,
                false,
            ).paraDesenho(true)
        }
        ExpressaoBase("nenhuma", "o", "acima", "inquieto", true, false).paraDesenho(false).boca shouldBe Boca.O
    }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.geracao

import io.github.alessandrosmarques.xadrezbruxo.regras.casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Roque, en passant e promoção: um teste para cada condição de borda da FIDE (passo 13). */
class LancesEspeciaisTest {
    private fun legais(fen: String): List<Lance> = GeradorLegal.lances(posicaoDe(fen))

    private fun roques(fen: String) = legais(fen).filter { it.ehRoque }.map { it.uci }

    private fun daCasa(
        fen: String,
        origem: String,
    ) = GeradorLegal.lancesDa(posicaoDe(fen), casa(origem))

    @Nested
    inner class Roque {
        // Reis e torres nas casas de origem, sem mais nada no caminho
        private val livre = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"

        @Test
        fun `deve rocar para os dois lados com o caminho livre`() {
            roques(livre) shouldContainExactlyInAnyOrder listOf("e1g1", "e1c1")
            roques("r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1") shouldContainExactlyInAnyOrder listOf("e8g8", "e8c8")
        }

        @Test
        fun `nao deve rocar sem o direito`() {
            // FIDE 3.8.2.1: o direito some de vez quando o rei ou a torre mexe
            roques("r3k2r/8/8/8/8/8/8/R3K2R w kq - 0 1").shouldBeEmpty()
            roques("r3k2r/8/8/8/8/8/8/R3K2R w Kkq - 0 1") shouldBe listOf("e1g1")
        }

        @Test
        fun `nao deve rocar com peca entre o rei e a torre`() {
            // Bispo em f1 fecha o curto; cavalo em b1 fecha o longo, mesmo sem o rei passar por b1
            roques("r3k2r/8/8/8/8/8/8/R3KB1R w KQkq - 0 1") shouldBe listOf("e1c1")
            roques("r3k2r/8/8/8/8/8/8/RN2K2R w KQkq - 0 1") shouldBe listOf("e1g1")
        }

        @Test
        fun `nao deve rocar com o rei em xeque`() {
            // Torre preta em e4 dá xeque pela coluna e
            roques("r3k2r/8/8/8/4r3/8/8/R3K2R w KQkq - 0 1").shouldBeEmpty()
        }

        @Test
        fun `nao deve rocar atravessando casa atacada`() {
            // f1 atacada pela torre de f4 fecha o curto; d1 atacada pela de d4 fecha o longo
            roques("r3k2r/8/8/8/5r2/8/8/R3K2R w KQkq - 0 1") shouldBe listOf("e1c1")
            roques("r3k2r/8/8/8/3r4/8/8/R3K2R w KQkq - 0 1") shouldBe listOf("e1g1")
        }

        @Test
        fun `nao deve rocar terminando em casa atacada`() {
            // g1 atacada pela torre de g4; c1 atacada pela de c4
            roques("r3k2r/8/8/8/6r1/8/8/R3K2R w KQkq - 0 1") shouldBe listOf("e1c1")
            roques("r3k2r/8/8/8/2r5/8/8/R3K2R w KQkq - 0 1") shouldBe listOf("e1g1")
        }

        @Test
        fun `deve rocar longo com b1 atacada porque o rei nao passa por ela`() {
            roques("r3k2r/8/8/8/1r6/8/8/R3K2R w KQkq - 0 1") shouldContainExactlyInAnyOrder listOf("e1g1", "e1c1")
        }

        @Test
        fun `deve rocar mesmo com a torre atacada`() {
            // Torres pretas em a4 e h4 atacam as torres brancas de a1 e h1
            roques("r3k2r/8/8/8/r6r/8/8/R3K2R w KQkq - 0 1") shouldContainExactlyInAnyOrder listOf("e1g1", "e1c1")
        }

        @Test
        fun `deve considerar ataque de cavalo e de peao nas casas do rei`() {
            // Cavalo em e3 ataca d1 e f1; peão preto em g2 ataca f1 e h1
            roques("r3k2r/8/8/8/8/4n3/8/R3K2R w KQkq - 0 1").shouldBeEmpty()
            roques("r3k2r/8/8/8/8/8/6p1/R3K2R w KQkq - 0 1") shouldBe listOf("e1c1")
        }

        @Test
        fun `deve levar a torre junto e tirar os roques das brancas`() {
            // Quando
            val curto = legais(livre).single { it.especial == LanceEspecial.ROQUE_CURTO }

            // Então
            Fen.escrever(posicaoDe(livre).aplicar(curto)) shouldBe "r3k2r/8/8/8/8/8/8/R4RK1 b kq - 1 1"
        }

        @Test
        fun `nao deve dar roque ao rei de quem nao joga`() {
            GeradorPseudoLegal.lancesDa(posicaoDe(livre), casa("e8")).filter { it.ehRoque }.shouldBeEmpty()
        }
    }

    @Nested
    inner class EnPassant {
        // O peão preto acabou de ir de d7 para d5, ao lado do peão branco de e5
        private val depoisDoAvanco = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2"

        @Test
        fun `deve capturar en passant logo depois do avanco duplo`() {
            // Quando
            val lance = daCasa(depoisDoAvanco, "e5").single { it.destino == casa("d6") }

            // Então: é captura especial e o peão de d5 sai do tabuleiro
            lance.especial shouldBe LanceEspecial.EN_PASSANT
            lance.captura shouldBe true
            Fen.escrever(posicaoDe(depoisDoAvanco).aplicar(lance)) shouldBe "4k3/8/3P4/8/8/8/8/4K3 b - - 0 2"
        }

        @Test
        fun `nao deve capturar en passant sem a casa marcada`() {
            // Mesma disposição, mas o avanço de d7 para d5 não foi o último lance
            daCasa("4k3/8/8/3pP3/8/8/8/4K3 w - - 0 2", "e5").map { it.destino.nome } shouldBe listOf("e6")
        }

        @Test
        fun `deve deixar os dois peoes vizinhos capturarem en passant`() {
            val lances = legais("4k3/8/8/2PpP3/8/8/8/4K3 w - d6 0 2").filter { it.especial == LanceEspecial.EN_PASSANT }

            lances.map { it.uci } shouldContainExactlyInAnyOrder listOf("c5d6", "e5d6")
        }

        @Test
        fun `deve capturar en passant tambem com as pretas`() {
            daCasa("4k3/8/8/8/3Pp3/8/8/4K3 b - d3 0 1", "e4").map { it.uci } shouldContain "e4d3"
        }

        @Test
        fun `nao deve capturar en passant quando abre a fileira para o rei`() {
            // Dado: rei preto em a4, peões em d4 e e4, dama branca em h4. Capturar en passant
            // tira os dois peões da 4ª fileira de uma vez e deixa o rei na mira da dama
            val fen = "8/8/8/8/k2Pp2Q/8/8/3K4 b - d3 0 1"

            // Então: o avanço simples continua valendo, a captura não
            val destinos = daCasa(fen, "e4").map { it.uci }
            destinos shouldNotContain "e4d3"
            destinos shouldContain "e4e3"
        }

        @Test
        fun `nao deve capturar en passant com peao cravado na diagonal`() {
            // Dado: peão branco em e5 cravado pelo bispo de g7 contra o rei em c3
            daCasa("4k3/6b1/8/3pP3/8/2K5/8/8 w - d6 0 2", "e5").shouldBeEmpty()
        }

        @Test
        fun `deve capturar en passant o peao que acabou de dar xeque`() {
            // Dado: o peão de d5 avançou duas casas e dá xeque no rei de e4
            val lances = legais("8/8/8/3pP3/4K3/8/8/k7 w - d6 0 2").map { it.uci }

            // Então: a captura en passant tira o xeque
            lances shouldContain "e5d6"
        }

        @Test
        fun `nao deve capturar en passant um lance depois`() {
            // Dado: as brancas não capturam na hora e jogam com o rei; as pretas respondem
            val posicao =
                posicaoDe(depoisDoAvanco)
                    .aplicar(Lance(casa("e1"), casa("e2")))
                    .aplicar(Lance(casa("e8"), casa("e7")))

            // Então: o direito de capturar en passant passou
            GeradorLegal.lancesDa(posicao, casa("e5")).map { it.destino.nome } shouldBe listOf("e6")
        }
    }

    @Nested
    inner class Promocao {
        @Test
        fun `deve promover a dama torre bispo ou cavalo e nunca a rei ou peao`() {
            // Quando
            val promocoes = daCasa("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b7").map { it.promocao }

            // Então
            promocoes shouldContainExactlyInAnyOrder
                listOf(TipoPeca.DAMA, TipoPeca.TORRE, TipoPeca.BISPO, TipoPeca.CAVALO)
        }

        @Test
        fun `nao deve promover avancando para casa ocupada`() {
            // Cavalo preto em b8 bloqueia, e não há peça em a8 nem c8 para capturar
            daCasa("1n2k3/1P6/8/8/8/8/8/4K3 w - - 0 1", "b7").shouldBeEmpty()
        }

        @Test
        fun `deve promover so com lance que tira o rei do xeque`() {
            // Dado: torre preta em a1 dá xeque no rei de e1 pela 1ª fileira; promover em b8 não
            // tapa essa linha, então nenhuma promoção é legal
            val lances = legais("4k3/1P6/8/8/8/8/8/r3K3 w - - 0 1")

            // Então
            lances.none { it.promocao != null } shouldBe true
        }

        @Test
        fun `deve manter a cor do peao na peca promovida`() {
            // Quando
            val lance = daCasa("4k3/8/8/8/8/8/6p1/K7 b - - 0 1", "g2").single { it.promocao == TipoPeca.CAVALO }

            // Então
            Fen.escrever(posicaoDe("4k3/8/8/8/8/8/6p1/K7 b - - 0 1").aplicar(lance)) shouldBe
                "4k3/8/8/8/8/8/8/K5n1 w - - 0 2"
        }
    }

    @Test
    fun `posicao inicial nao tem lance especial`() {
        GeradorLegal.lances(Posicao.inicial()).none { it.ehRoque || it.especial == LanceEspecial.EN_PASSANT } shouldBe
            true
    }
}

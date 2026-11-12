package io.github.alessandrosmarques.xadrezbruxo.regras.fim

import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.posicaoDe
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/** Joga os lances em UCI a partir de [inicio] e devolve o histórico, da inicial à última. */
internal fun jogar(
    inicio: Posicao,
    vararg lances: String,
): List<Posicao> =
    lances.fold(listOf(inicio)) { historico, uci ->
        val atual = historico.last()
        val lance = requireNotNull(GeradorLegal.lances(atual).find { it.uci == uci }) { "lance ilegal no teste: $uci" }
        historico + atual.aplicar(lance)
    }

class ArbitroTest {
    private fun situacao(fen: String) = Arbitro.avaliar(listOf(posicaoDe(fen)))

    // Os dois cavalos de cada lado saem e voltam: a posição inicial se repete a cada 4 meios-lances
    private val idaEVolta = arrayOf("g1f3", "g8f6", "f3g1", "f6g8")

    @Nested
    inner class SemLance {
        @Test
        fun `deve dar xeque-mate a quem deu o ultimo lance`() {
            // Mate do pastor: as pretas jogam e não têm lance
            situacao("r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4").fim shouldBe
                FimDePartida.XequeMate(Cor.BRANCA)
        }

        @Test
        fun `deve dar afogamento sem xeque e sem lance`() {
            // Rei preto em h8 cercado pela dama em f7 e pelo rei em g6, sem estar em xeque
            situacao("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1").fim shouldBe FimDePartida.Afogamento
        }

        @Test
        fun `deve continuar a partida com lances disponiveis`() {
            val situacao = Arbitro.avaliar(listOf(Posicao.inicial()))

            situacao.fim.shouldBeNull()
            situacao.acabou shouldBe false
            situacao.reivindicacoes.shouldBeEmpty()
        }
    }

    @Nested
    inner class MaterialInsuficiente {
        @Test
        fun `deve empatar so com os reis ou com um bispo ou cavalo a mais`() {
            listOf(
                "8/8/8/4k3/8/8/8/4K3 w - - 0 1",
                "8/8/8/4k3/8/8/8/2B1K3 w - - 0 1",
                "8/8/8/4k3/8/8/8/1N2K3 w - - 0 1",
                "8/8/8/4k3/8/8/8/4K1n1 w - - 0 1",
            ).forEach { fen -> situacao(fen).fim shouldBe FimDePartida.MaterialInsuficiente }
        }

        @Test
        fun `deve empatar com bispos so em casas da mesma cor`() {
            // c1 e f8 são casas escuras, assim como a3
            situacao("5b2/8/8/4k3/8/B7/8/2B1K3 w - - 0 1").fim shouldBe FimDePartida.MaterialInsuficiente
        }

        @Test
        fun `nao deve empatar quando ainda ha mate possivel`() {
            listOf(
                // bispos em cores diferentes (c1 escura, c8 clara)
                "2b5/8/8/4k3/8/8/8/2B1K3 w - - 0 1",
                // dois cavalos: o mate existe se o outro lado errar
                "8/8/8/4k3/8/8/8/1N2KN2 w - - 0 1",
                // cavalo contra cavalo, bispo contra cavalo
                "6n1/8/8/4k3/8/8/8/1N2K3 w - - 0 1",
                "6n1/8/8/4k3/8/8/8/2B1K3 w - - 0 1",
                // peão, torre ou dama bastam
                "8/8/8/4k3/8/8/4P3/4K3 w - - 0 1",
                "8/8/8/4k3/8/8/8/R3K3 w - - 0 1",
                "8/8/8/4k3/8/8/8/3QK3 w - - 0 1",
            ).forEach { fen -> Arbitro.materialInsuficiente(posicaoDe(fen)) shouldBe false }
        }

        @Test
        fun `deve dizer quem ainda pode dar mate quando o tempo do outro acaba`() {
            // Só o rei nunca dá mate; dama dá
            val damaContraRei = posicaoDe("8/8/8/4k3/8/8/8/3QK3 w - - 0 1")
            Arbitro.podeDarMate(damaContraRei, Cor.BRANCA) shouldBe true
            Arbitro.podeDarMate(damaContraRei, Cor.PRETA) shouldBe false

            // Cavalo contra peão: o mate de ajuda existe, então a queda da bandeira perde
            val cavaloContraPeao = posicaoDe("8/8/8/4k3/4p3/8/8/1N2K3 w - - 0 1")
            Arbitro.podeDarMate(cavaloContraPeao, Cor.BRANCA) shouldBe true

            // Rei e bispo contra rei: ninguém dá mate
            Arbitro.podeDarMate(posicaoDe("8/8/8/4k3/8/8/8/2B1K3 w - - 0 1"), Cor.BRANCA) shouldBe false
        }
    }

    @Nested
    inner class Contadores {
        // Mate do corredor em um lance (Ta8#), com o contador quase no limite
        private val antesDoMate = "6k1/5ppp/8/8/8/8/8/R5K1 w - - 149 120"

        @Test
        fun `deve permitir pedir empate com 50 lances sem captura nem peao`() {
            situacao("8/5k2/8/8/8/8/2K5/3R4 w - - 100 120").reivindicacoes shouldBe
                setOf(Reivindicacao.CINQUENTA_LANCES)
            situacao("8/5k2/8/8/8/8/2K5/3R4 w - - 99 120").reivindicacoes.shouldBeEmpty()
        }

        @Test
        fun `deve empatar sozinho com 75 lances sem captura nem peao`() {
            // Quando: o rei anda e o contador chega a 150
            val historico = jogar(posicaoDe(antesDoMate), "g1f1")

            // Então
            Arbitro.avaliar(historico).fim shouldBe FimDePartida.SetentaECincoLances
        }

        @Test
        fun `deve valer o mate mesmo no lance que completa 75 lances`() {
            // FIDE 9.6.2: o empate só vale se o último lance não deu mate
            val historico = jogar(posicaoDe(antesDoMate), "a1a8")

            Arbitro.avaliar(historico).fim shouldBe FimDePartida.XequeMate(Cor.BRANCA)
        }
    }

    @Nested
    inner class Repeticao {
        @Test
        fun `deve permitir pedir empate na terceira repeticao`() {
            // Quando: duas idas e voltas fazem a posição inicial aparecer pela 3ª vez
            val historico = jogar(Posicao.inicial(), *idaEVolta, *idaEVolta)

            // Então
            Arbitro.repeticoes(historico) shouldBe 3
            Arbitro.avaliar(historico).reivindicacoes shouldBe setOf(Reivindicacao.REPETICAO_TRIPLA)
            Arbitro.avaliar(historico).fim.shouldBeNull()
        }

        @Test
        fun `deve empatar sozinho na quinta repeticao`() {
            val historico = jogar(Posicao.inicial(), *idaEVolta, *idaEVolta, *idaEVolta, *idaEVolta)

            Arbitro.repeticoes(historico) shouldBe 5
            Arbitro.avaliar(historico).fim shouldBe FimDePartida.RepeticaoQuintupla
        }

        @Test
        fun `nao deve contar como a mesma posicao com direitos de roque diferentes`() {
            // Dado: as torres do rei vão e voltam; as peças ficam como no início, mas os dois
            // lados perderam o roque curto (FIDE 9.2.3.2)
            val semRoqueCurto =
                jogar(Posicao.inicial(), "g1f3", "g8f6", "h1g1", "h8g8", "g1h1", "g8h8", "f3g1", "f6g8")

            // Quando: mais duas idas e voltas
            val historico = jogar(semRoqueCurto.last(), *idaEVolta, *idaEVolta)
            val partida = semRoqueCurto + historico.drop(1)

            // Então: a disposição inicial apareceu 4 vezes, mas com roque completo só 1; a posição
            // sem roque curto aparece 3 vezes e é ela que permite pedir o empate
            partida.count { Zobrist.hash(it) == Zobrist.hash(Posicao.inicial()) } shouldBe 1
            Arbitro.repeticoes(partida) shouldBe 3
            Arbitro.avaliar(partida).reivindicacoes shouldBe setOf(Reivindicacao.REPETICAO_TRIPLA)
        }

        @Test
        fun `deve recusar historico vazio`() {
            shouldThrow<IllegalArgumentException> { Arbitro.avaliar(emptyList()) }
        }
    }
}

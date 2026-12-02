package io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/**
 * Quem é cada peça no tabuleiro (passo 37, doc 05 §1): a identidade anda com a peça, sai na
 * captura, a torre a leva no roque e o peão promovido continua o mesmo personagem (RF-29).
 */
class IdentidadesTest {
    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun posicao(fen: String): Posicao = (Fen.ler(fen) as Resultado.Sucesso).valor

    /** Joga os [ucis] a partir de [inicial] e devolve os lances (para refazer as identidades). */
    private fun lances(
        inicial: Posicao,
        vararg ucis: String,
    ): List<Lance> {
        var atual = inicial
        return ucis.map { uci ->
            GeradorLegal.lances(atual).single { it.uci == uci }.also { atual = atual.aplicar(it) }
        }
    }

    @Test
    fun `deve dar identidade as 32 pecas da posicao inicial com o exercito espelhado nas pretas`() {
        val identidades = Identidades.naPosicao(Posicao.inicial())

        identidades.size shouldBe 32
        identidades[casa("e1")] shouldBe PecaComIdentidade(Cor.BRANCA, id("rei-e1"))
        identidades[casa("e8")] shouldBe PecaComIdentidade(Cor.PRETA, id("rei-e1"))
        identidades[casa("d8")] shouldBe PecaComIdentidade(Cor.PRETA, id("dama-d1"))
        identidades[casa("a7")] shouldBe PecaComIdentidade(Cor.PRETA, id("peao-a2"))
        identidades[casa("g1")] shouldBe PecaComIdentidade(Cor.BRANCA, id("cavalo-g1"))
    }

    @Test
    fun `deve levar a identidade junto com a peca`() {
        val inicial = Posicao.inicial()

        val identidades = Identidades.aposLances(inicial, lances(inicial, "e2e4", "g8f6"))

        identidades[casa("e4")] shouldBe PecaComIdentidade(Cor.BRANCA, id("peao-e2"))
        identidades[casa("f6")] shouldBe PecaComIdentidade(Cor.PRETA, id("cavalo-g1"))
        identidades[casa("e2")].shouldBeNull()
    }

    @Test
    fun `deve tirar a identidade da peca capturada`() {
        val inicial = Posicao.inicial()

        val identidades = Identidades.aposLances(inicial, lances(inicial, "e2e4", "d7d5", "e4d5"))

        identidades[casa("d5")] shouldBe PecaComIdentidade(Cor.BRANCA, id("peao-e2"))
        identidades.values.count { it.cor == Cor.PRETA } shouldBe 15
        identidades.values.none { it == PecaComIdentidade(Cor.PRETA, id("peao-d2")) } shouldBe true
    }

    @Test
    fun `deve tirar a identidade do peao capturado en passant que nao esta na casa de destino`() {
        val inicial = Posicao.inicial()

        val identidades = Identidades.aposLances(inicial, lances(inicial, "e2e4", "a7a6", "e4e5", "d7d5", "e5d6"))

        identidades[casa("d6")] shouldBe PecaComIdentidade(Cor.BRANCA, id("peao-e2"))
        identidades[casa("d5")].shouldBeNull()
        identidades.values.count { it.cor == Cor.PRETA } shouldBe 15
    }

    @Test
    fun `deve levar a torre no roque curto e no longo das duas cores`() {
        // Só reis e torres, todos na casa de origem
        val inicial = posicao("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")

        val identidades = Identidades.aposLances(inicial, lances(inicial, "e1c1", "e8g8"))

        identidades[casa("c1")] shouldBe PecaComIdentidade(Cor.BRANCA, id("rei-e1"))
        identidades[casa("d1")] shouldBe PecaComIdentidade(Cor.BRANCA, id("torre-a1"))
        identidades[casa("g8")] shouldBe PecaComIdentidade(Cor.PRETA, id("rei-e1"))
        identidades[casa("f8")] shouldBe PecaComIdentidade(Cor.PRETA, id("torre-h1"))
        identidades[casa("a1")].shouldBeNull()
        identidades[casa("h8")].shouldBeNull()
    }

    @Test
    fun `deve manter a identidade do peao promovido mesmo depois de a nova peca se mover`() {
        // Dado: o peão de a2 (Peão no elenco) corre até a8 contra o rei sozinho
        val inicial = posicao("4k3/8/8/8/8/8/P7/4K3 w - - 0 1")
        val jogados =
            lances(inicial, "a2a4", "e8d7", "a4a5", "d7e7", "a5a6", "e7d7", "a6a7", "d7e7", "a7a8q", "e7f7", "a8a1")

        // Quando
        val naPromocao = Identidades.aposLances(inicial, jogados.dropLast(2))
        val depois = Identidades.aposLances(inicial, jogados)

        // Então: virou dama, mas é o mesmo personagem (RF-29), na promoção e depois de andar
        jogados.dropLast(2).last().promocao shouldBe TipoPeca.DAMA
        naPromocao[casa("a8")] shouldBe PecaComIdentidade(Cor.BRANCA, id("peao-a2"))
        depois[casa("a1")] shouldBe PecaComIdentidade(Cor.BRANCA, id("peao-a2"))
        depois[casa("a8")].shouldBeNull()
    }

    @Test
    fun `deve dar a mesma identidade ao desfazer e refazer porque tudo sai do historico`() {
        val inicial = Posicao.inicial()
        val jogados = lances(inicial, "e2e4", "e7e5", "g1f3", "b8c6")

        val completo = Identidades.aposLances(inicial, jogados)

        // Desfazer o último lance é só refazer com um lance a menos; refazer volta ao mesmo lugar
        val desfeito = Identidades.aposLances(inicial, jogados.dropLast(1))
        val refeito = Identidades.aplicar(desfeito, jogados.last())

        desfeito[casa("b8")] shouldBe PecaComIdentidade(Cor.PRETA, id("cavalo-b1"))
        desfeito[casa("c6")].shouldBeNull()
        refeito shouldBe completo
    }

    @Test
    fun `deve dar identidade so as pecas que estao na casa de origem numa posicao montada`() {
        // Rei branco fora de e1 e peão em a3: só o rei preto em e8 e a torre de h1 têm identidade
        val identidades = Identidades.naPosicao(posicao("4k3/8/8/8/8/P7/8/3K3R w - - 0 1"))

        identidades.values.map { it.personagem.codigo } shouldContainExactlyInAnyOrder listOf("rei-e1", "torre-h1")
    }

    @Test
    fun `deve conhecer os 16 personagens e espelhar a casa nas pretas`() {
        IdPersonagem.TODOS.size shouldBe 16
        IdPersonagem.TODOS
            .map { it.codigo }
            .toSet()
            .size shouldBe 16
        id("peao-c2").casaInicial(Cor.PRETA) shouldBe casa("c7")
        id("dama-d1").casaInicial(Cor.PRETA) shouldBe casa("d8")
        id("torre-h1").casaInicial(Cor.BRANCA) shouldBe casa("h1")
        IdPersonagem.doCodigo("rei-d1").shouldBeNull()
        IdPersonagem.doCodigo("rainha-d1").shouldBeNull()
        assertThrows<IllegalArgumentException> { IdPersonagem(TipoPeca.REI, casa("d1")) }
        Peca(Cor.BRANCA, id("bispo-f1").tipo) shouldBe Peca(Cor.BRANCA, TipoPeca.BISPO)
    }
}

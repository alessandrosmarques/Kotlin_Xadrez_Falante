package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class SelecaoDeLanceTest {
    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome))

    private fun casas(vararg nomes: String) = nomes.map { casa(it) }.toSet()

    private val inicial = Posicao.inicial()

    @Test
    fun `deve selecionar a peca de quem joga e mostrar os destinos`() {
        // Quando
        val resultado = SelecaoDeLance().tocar(inicial, casa("e2"))

        // Então
        resultado.lance.shouldBeNull()
        resultado.selecao.origem shouldBe casa("e2")
        resultado.selecao.destinos shouldBe casas("e3", "e4")
    }

    @Test
    fun `deve jogar ao tocar num destino e limpar a selecao`() {
        // Dado
        val selecionado = SelecaoDeLance().tocar(inicial, casa("g1")).selecao

        // Quando
        val resultado = selecionado.tocar(inicial, casa("f3"))

        // Então
        resultado.lance?.uci shouldBe "g1f3"
        resultado.selecao shouldBe SelecaoDeLance()
    }

    @Test
    fun `deve soltar ao tocar de novo na peca selecionada e trocar ao tocar noutra`() {
        val e2 = SelecaoDeLance().tocar(inicial, casa("e2")).selecao

        e2.tocar(inicial, casa("e2")).selecao shouldBe SelecaoDeLance()
        e2.tocar(inicial, casa("d2")).selecao.origem shouldBe casa("d2")
    }

    @Test
    fun `nao deve fazer nada no toque invalido`() {
        // Casa vazia, peça adversária e casa que não é destino: nada muda e não há erro
        val nada = SelecaoDeLance()
        val e2 = nada.tocar(inicial, casa("e2")).selecao

        nada.tocar(inicial, casa("e4")) shouldBe ResultadoDoGesto(nada)
        nada.tocar(inicial, casa("e7")) shouldBe ResultadoDoGesto(nada)
        e2.tocar(inicial, casa("e5")) shouldBe ResultadoDoGesto(e2)
        e2.tocar(inicial, casa("d7")) shouldBe ResultadoDoGesto(e2)
    }

    @Test
    fun `deve separar destinos simples e capturas`() {
        // O cavalo de f3 do wireframe da partida pode capturar o peão de e5
        val posicao =
            requireNotNull(Fen.ler("r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4").valorOuNull())

        val f3 = SelecaoDeLance().tocar(posicao, casa("f3")).selecao

        f3.destinos shouldBe casas("g1", "d4", "g5", "h4")
        f3.capturas shouldBe casas("e5")
    }

    @Test
    fun `deve jogar arrastando da origem ao destino`() {
        // Pegar seleciona; soltar no destino joga
        val pegou = SelecaoDeLance().pegar(inicial, casa("b1"))
        val resultado = pegou.soltar(casa("c3"))

        resultado.lance?.uci shouldBe "b1c3"
    }

    @Test
    fun `deve devolver a peca quando o arrasto termina fora de um destino`() {
        val pegou = SelecaoDeLance().pegar(inicial, casa("b1"))

        pegou.soltar(casa("b4")) shouldBe ResultadoDoGesto(pegou)
        pegou.soltar(null) shouldBe ResultadoDoGesto(pegou)
        // Pegar a peça já selecionada não a solta (diferente do toque)
        pegou.pegar(inicial, casa("b1")).origem shouldBe casa("b1")
        // Pegar peça adversária não faz nada
        SelecaoDeLance().pegar(inicial, casa("b8")) shouldBe SelecaoDeLance()
    }

    @Test
    fun `deve deixar a promocao pendente ate o jogador escolher`() {
        // Quando: o peão de b7 chega a b8
        val resultado = SelecaoDeLance().tocar(promocao, casa("b7")).selecao.tocar(promocao, casa("b8"))

        // Então: nenhum lance ainda; o balão abre sobre b8
        resultado.lance.shouldBeNull()
        resultado.selecao.promocaoPendente shouldBe casa("b8")
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = TipoPeca::class, names = ["DAMA", "TORRE", "BISPO", "CAVALO"])
    fun `deve promover a peca escolhida`(tipo: TipoPeca) {
        // Dado: promoção pendente em b8
        val pendente =
            SelecaoDeLance()
                .tocar(promocao, casa("b7"))
                .selecao
                .tocar(promocao, casa("b8"))
                .selecao

        // Quando
        val resultado = pendente.escolherPromocao(tipo)

        // Então: o lance sai com a peça escolhida e a seleção some
        resultado.lance?.uci shouldBe "b7b8" + tipo.simboloFen
        resultado.lance?.promocao shouldBe tipo
        resultado.selecao shouldBe SelecaoDeLance()
    }

    @Test
    fun `deve promover tambem arrastando ate a ultima fileira`() {
        val pendente = SelecaoDeLance().pegar(promocao, casa("b7")).soltar(casa("b8")).selecao

        pendente.promocaoPendente shouldBe casa("b8")
        pendente.escolherPromocao(TipoPeca.CAVALO).lance?.uci shouldBe "b7b8n"
    }

    @Test
    fun `deve fechar o balao sem jogar ao tocar no tabuleiro`() {
        // Dado
        val pendente =
            SelecaoDeLance()
                .tocar(promocao, casa("b7"))
                .selecao
                .tocar(promocao, casa("b8"))
                .selecao

        // Quando: toca em qualquer casa com o balão aberto
        val resultado = pendente.tocar(promocao, casa("e4"))

        // Então: o balão fecha, o peão continua selecionado e nenhum lance sai
        resultado.lance.shouldBeNull()
        resultado.selecao.promocaoPendente.shouldBeNull()
        resultado.selecao.origem shouldBe casa("b7")
    }

    @Test
    fun `nao deve aceitar promocao a rei nem sem promocao pendente`() {
        val pendente =
            SelecaoDeLance()
                .tocar(promocao, casa("b7"))
                .selecao
                .tocar(promocao, casa("b8"))
                .selecao

        pendente.escolherPromocao(TipoPeca.REI) shouldBe ResultadoDoGesto(pendente)
        SelecaoDeLance().escolherPromocao(TipoPeca.DAMA) shouldBe ResultadoDoGesto(SelecaoDeLance())
    }

    // Peão branco em b7 com b8 livre
    private val promocao = requireNotNull(Fen.ler("4k3/1P6/8/8/8/8/8/4K3 w - - 0 1").valorOuNull())
}

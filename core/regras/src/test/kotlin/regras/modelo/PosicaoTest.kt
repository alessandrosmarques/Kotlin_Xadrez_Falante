package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldStartWith
import org.junit.jupiter.api.Test

class PosicaoTest {
    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome))

    private val reiBranco = Peca(Cor.BRANCA, TipoPeca.REI)
    private val reiPreto = Peca(Cor.PRETA, TipoPeca.REI)

    @Test
    fun `deve montar a posicao inicial com 32 pecas e todos os roques`() {
        // Quando
        val posicao = Posicao.inicial()

        // Então
        posicao.pecas shouldHaveSize 32
        posicao[casa("e1")] shouldBe reiBranco
        posicao[casa("d8")] shouldBe Peca(Cor.PRETA, TipoPeca.DAMA)
        posicao[casa("g2")] shouldBe Peca(Cor.BRANCA, TipoPeca.PEAO)
        posicao[casa("e4")].shouldBeNull()
        posicao.vez shouldBe Cor.BRANCA
        posicao.roques shouldBe DireitosRoque.TODOS
        posicao.enPassant.shouldBeNull()
        posicao.meiosLances shouldBe 0
        posicao.numeroLance shouldBe 1
    }

    @Test
    fun `deve desenhar a posicao inicial no toString`() {
        Posicao.inicial().toString() shouldStartWith "rnbqkbnr\npppppppp\n........\n"
    }

    @Test
    fun `nao deve mudar quando o mapa usado para criar muda depois`() {
        // Dado
        val pecas = mutableMapOf(casa("e1") to reiBranco, casa("e8") to reiPreto)
        val posicao = Posicao.criar(pecas)

        // Quando
        pecas[casa("d1")] = Peca(Cor.BRANCA, TipoPeca.DAMA)

        // Então
        posicao[casa("d1")].shouldBeNull()
        posicao.pecas shouldHaveSize 2
    }

    @Test
    fun `deve listar as pecas de a1 a h8`() {
        // Dado: peças fora de ordem no mapa
        val posicao =
            Posicao.criar(
                mapOf(casa("e8") to reiPreto, casa("a1") to Peca(Cor.BRANCA, TipoPeca.TORRE), casa("e1") to reiBranco),
            )

        // Então
        posicao.pecas.map { it.first.nome } shouldBe listOf("a1", "e1", "e8")
    }

    @Test
    fun `deve achar a casa do rei de cada cor`() {
        // Dado
        val posicao = Posicao.criar(mapOf(casa("g1") to reiBranco, casa("b8") to reiPreto))

        // Então
        posicao.casaDoRei(Cor.BRANCA) shouldBe casa("g1")
        posicao.casaDoRei(Cor.PRETA) shouldBe casa("b8")
        Posicao.criar(emptyMap()).casaDoRei(Cor.BRANCA).shouldBeNull()
    }

    @Test
    fun `deve ser igual a outra posicao com o mesmo conteudo`() {
        Posicao.inicial() shouldBe Posicao.inicial()
        Posicao.inicial().hashCode() shouldBe Posicao.inicial().hashCode()
        // Mesmas peças e roques, só muda a vez
        val vezDasPretas = Posicao.criar(Posicao.inicial().pecas.toMap(), vez = Cor.PRETA, roques = DireitosRoque.TODOS)
        Posicao.inicial() shouldNotBe vezDasPretas
    }

    @Test
    fun `deve aceitar en passant na sexta fileira quando as brancas jogam`() {
        // Dado: o peão preto acabou de ir de d7 para d5
        val posicao =
            Posicao.criar(
                mapOf(casa("e1") to reiBranco, casa("e8") to reiPreto, casa("d5") to Peca(Cor.PRETA, TipoPeca.PEAO)),
                enPassant = casa("d6"),
            )

        // Então
        posicao.enPassant shouldBe casa("d6")
    }

    @Test
    fun `deve recusar en passant que nao combina com a vez`() {
        // Pretas jogam: o peão que avançou é branco, então a casa é da 3ª fileira, não da 6ª
        shouldThrow<IllegalArgumentException> {
            Posicao.criar(emptyMap(), vez = Cor.PRETA, enPassant = casa("d6"))
        }
        shouldThrow<IllegalArgumentException> {
            Posicao.criar(emptyMap(), vez = Cor.BRANCA, enPassant = casa("d4"))
        }
    }

    @Test
    fun `deve recusar contadores invalidos`() {
        shouldThrow<IllegalArgumentException> { Posicao.criar(emptyMap(), meiosLances = -1) }
        shouldThrow<IllegalArgumentException> { Posicao.criar(emptyMap(), numeroLance = 0) }
    }
}

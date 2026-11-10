package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DireitosRoqueTest {
    @Test
    fun `deve escrever o campo de roque do FEN`() {
        DireitosRoque.TODOS.fen shouldBe "KQkq"
        DireitosRoque.NENHUM.fen shouldBe "-"
        DireitosRoque(brancasCurto = true, brancasLongo = false, pretasCurto = false, pretasLongo = true)
            .toString() shouldBe "Kq"
    }

    @Test
    fun `deve perder os dois direitos quando o rei mexe`() {
        // Quando
        val direitos = DireitosRoque.TODOS.semOsDe(Cor.BRANCA)

        // Então
        direitos.fen shouldBe "kq"
        DireitosRoque.TODOS.semOsDe(Cor.PRETA).fen shouldBe "KQ"
    }

    @Test
    fun `deve perder so o direito do lado da torre que mexeu`() {
        DireitosRoque.TODOS.sem(Cor.BRANCA, LadoRoque.CURTO).fen shouldBe "Qkq"
        DireitosRoque.TODOS.sem(Cor.BRANCA, LadoRoque.LONGO).fen shouldBe "Kkq"
        DireitosRoque.TODOS.sem(Cor.PRETA, LadoRoque.CURTO).fen shouldBe "KQq"
        DireitosRoque.TODOS.sem(Cor.PRETA, LadoRoque.LONGO).fen shouldBe "KQk"
    }

    @Test
    fun `deve responder se a cor tem o direito de cada lado`() {
        // Dado: só o roque curto das brancas e o longo das pretas
        val direitos = DireitosRoque(brancasCurto = true, brancasLongo = false, pretasCurto = false, pretasLongo = true)

        // Então
        direitos.tem(Cor.BRANCA, LadoRoque.CURTO) shouldBe true
        direitos.tem(Cor.BRANCA, LadoRoque.LONGO) shouldBe false
        direitos.tem(Cor.PRETA, LadoRoque.CURTO) shouldBe false
        direitos.tem(Cor.PRETA, LadoRoque.LONGO) shouldBe true
    }
}

package io.github.alessandrosmarques.xadrezbruxo.regras.modelo

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LanceTest {
    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome))

    @Test
    fun `deve escrever lance comum em UCI`() {
        Lance(casa("e2"), casa("e4"), especial = LanceEspecial.AVANCO_DUPLO).uci shouldBe "e2e4"
    }

    @Test
    fun `deve escrever promocao em UCI com a letra minuscula`() {
        // Dado: peão captura em d8 e vira cavalo
        val lance = Lance(casa("e7"), casa("d8"), promocao = TipoPeca.CAVALO, captura = true)

        // Então
        lance.uci shouldBe "e7d8n"
        lance.toString() shouldBe "e7d8n"
    }

    @Test
    fun `deve escrever roque como movimento do rei`() {
        // Dado
        val curto = Lance(casa("e1"), casa("g1"), especial = LanceEspecial.ROQUE_CURTO)
        val longo = Lance(casa("e8"), casa("c8"), especial = LanceEspecial.ROQUE_LONGO)

        // Então
        curto.uci shouldBe "e1g1"
        curto.ehRoque shouldBe true
        longo.ehRoque shouldBe true
        Lance(casa("g1"), casa("f3")).ehRoque shouldBe false
    }

    @Test
    fun `deve recusar promocao a rei ou peao`() {
        shouldThrow<IllegalArgumentException> { Lance(casa("a7"), casa("a8"), promocao = TipoPeca.REI) }
        shouldThrow<IllegalArgumentException> { Lance(casa("a7"), casa("a8"), promocao = TipoPeca.PEAO) }
    }

    @Test
    fun `deve recusar combinacoes impossiveis de flags`() {
        shouldThrow<IllegalArgumentException> { Lance(casa("e2"), casa("e2")) }
        shouldThrow<IllegalArgumentException> {
            Lance(casa("e5"), casa("d6"), especial = LanceEspecial.EN_PASSANT)
        }
        shouldThrow<IllegalArgumentException> {
            Lance(casa("e1"), casa("g1"), captura = true, especial = LanceEspecial.ROQUE_CURTO)
        }
        shouldThrow<IllegalArgumentException> {
            Lance(casa("e7"), casa("e8"), promocao = TipoPeca.DAMA, especial = LanceEspecial.AVANCO_DUPLO)
        }
        shouldThrow<IllegalArgumentException> {
            Lance(casa("e2"), casa("d4"), captura = true, especial = LanceEspecial.AVANCO_DUPLO)
        }
    }

    @Test
    fun `deve aceitar en passant marcado como captura`() {
        val lance = Lance(casa("e5"), casa("d6"), captura = true, especial = LanceEspecial.EN_PASSANT)

        lance.uci shouldBe "e5d6"
    }
}

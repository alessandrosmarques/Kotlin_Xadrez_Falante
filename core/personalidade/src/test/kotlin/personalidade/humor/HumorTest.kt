package io.github.alessandrosmarques.xadrezbruxo.personalidade.humor

import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** O humor no rosto (passo 43): pela faixa, com o medo na frente, modulando o temperamento. */
class HumorTest {
    private val temperamentos =
        requireNotNull(
            CarregadorDeCatalogos.doRecurso().valorOuNull(),
        ).temperamentos.associateBy {
            it.id
        }

    private fun base(id: String): ExpressaoBase = temperamentos.getValue(id).expressaoBase

    @Test
    fun `deve tirar o humor da faixa e por o medo na frente`() {
        Humor.de(FaixaDeComportamento.LEAL, ameacada = false) shouldBe Humor.CONFIANTE
        Humor.de(FaixaDeComportamento.NEUTRA, ameacada = false) shouldBe Humor.NEUTRO
        Humor.de(FaixaDeComportamento.DESCONFIADA, ameacada = false) shouldBe Humor.DESCONFIADO
        Humor.de(FaixaDeComportamento.REBELDE, ameacada = false) shouldBe Humor.BRAVO
        Humor.de(FaixaDeComportamento.LEAL, ameacada = true) shouldBe Humor.COM_MEDO
        Humor.de(FaixaDeComportamento.REBELDE, ameacada = true) shouldBe Humor.COM_MEDO
    }

    @Test
    fun `deve manter a base no humor neutro`() {
        temperamentos.values.forEach { Humor.modular(it.expressaoBase, Humor.NEUTRO) shouldBe it.expressaoBase }
    }

    @Test
    fun `deve mostrar o humor e manter o que e do temperamento`() {
        // O sábio sonolento bravo perde a pálpebra caída; desconfiado, mantém
        val sonolento = base("sabio-sonolento")
        Humor.modular(sonolento, Humor.BRAVO) shouldBe
            sonolento.copy(sobrancelha = "bravo", boca = "careta", pose = "cintura", palpebra = false)
        Humor.modular(sonolento, Humor.DESCONFIADO).palpebra shouldBe true

        // O aventureiro confiante continua olhando para a frente; o irônico confiante segue torto
        Humor.modular(base("aventureiro"), Humor.CONFIANTE).olhar shouldBe "frente"
        Humor.modular(base("educado-ironico"), Humor.CONFIANTE).boca shouldBe "torto"

        // O medroso confiante para de suar; qualquer um com medo sua e ergue os braços
        Humor.modular(base("medroso"), Humor.CONFIANTE).suor shouldBe false
        val comMedo = Humor.modular(base("confiante-mandao"), Humor.COM_MEDO)
        comMedo.suor shouldBe true
        comMedo.pose shouldBe "acima"
        comMedo.boca shouldBe "o"
    }

    @Test
    fun `deve dar sempre codigos que o desenho conhece`() {
        temperamentos.values.forEach { temperamento ->
            Humor.entries.forEach { humor ->
                val rosto = Humor.modular(temperamento.expressaoBase, humor)
                (rosto.sobrancelha in ExpressaoBase.SOBRANCELHAS) shouldBe true
                (rosto.boca in ExpressaoBase.BOCAS) shouldBe true
                (rosto.pose in ExpressaoBase.POSES) shouldBe true
            }
        }
    }
}

package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Boca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Pose
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ElencoDoWireframeTest {
    private val elenco = posicaoInicialDoWireframe()

    private fun na(casa: String): PecaNaCasa =
        elenco.single {
            "abcdefgh"[it.coluna] == casa[0] &&
                it.fileira + 1 == casa[1].digitToInt()
        }

    @Test
    fun `deve montar as 32 pecas da posicao inicial`() {
        elenco shouldHaveSize 32
        na("e1").figura shouldBe FiguraPeca.REI
        na("d8").figura shouldBe FiguraPeca.DAMA
        na("g7").lado shouldBe LadoPeca.PRETO
    }

    @Test
    fun `deve repetir os sorteios de pecas js`() {
        // Valores calculados no Node com o rnd() de docs/visual/pecas.js (semente 42)
        na("a8").expressao.olharX shouldBe (0.1213f plusOrMinus 0.0001f)
        na("a7").expressao.olharX shouldBe (-0.0332f plusOrMinus 0.0001f)
        na("b7").expressao.olharX shouldBe (0.4585f plusOrMinus 0.0001f)
        na("a2").expressao.olharX shouldBe (-0.8764f plusOrMinus 0.0001f)
        na("a2").expressao.olharY shouldBe (-0.4400f plusOrMinus 0.0001f)
        na("a1").expressao.olharY shouldBe (-0.2898f plusOrMinus 0.0001f)
        na("h1").expressao.olharX shouldBe (-0.2791f plusOrMinus 0.0001f)
    }

    @Test
    fun `deve sortear o humor dos peoes como no wireframe`() {
        // a7 caiu no 5º humor preto (boca reta), b7 no 2º (careta), a2 no 2º branco (sorriso), b2 no 5º (dentes)
        na("a7").expressao.boca shouldBe Boca.RETO
        na("b7").expressao.boca shouldBe Boca.CARETA
        na("a2").expressao.boca shouldBe Boca.SORRISO
        na("b2").expressao.boca shouldBe Boca.DENTES
    }

    @Test
    fun `deve manter o peao medroso de e2 e o rei branco nervoso`() {
        na("e2").expressao.pose shouldBe Pose.ACIMA
        na("e2").expressao.suor shouldBe true
        na("e1").expressao shouldBe Expressao.doWireframe(FiguraPeca.REI, LadoPeca.BRANCO)
    }
}

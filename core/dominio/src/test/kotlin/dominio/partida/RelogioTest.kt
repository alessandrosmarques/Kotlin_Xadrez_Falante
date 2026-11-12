package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RelogioTest {
    private val cincoMinutos = 5 * 60_000L
    private val novo = Relogio.novo(ControleDeTempo.CINCO_MAIS_TRES)

    @Test
    fun `deve comecar parado com o tempo cheio para os dois lados`() {
        novo.correndo shouldBe false
        novo.vez shouldBe Cor.BRANCA
        novo.restante(Cor.BRANCA, agora = 99_999) shouldBe cincoMinutos
        novo.restante(Cor.PRETA, agora = 99_999) shouldBe cincoMinutos
    }

    @Test
    fun `deve descontar so de quem tem a vez`() {
        val correndo = novo.iniciar(agora = 1_000)

        correndo.restante(Cor.BRANCA, agora = 11_000) shouldBe cincoMinutos - 10_000
        correndo.restante(Cor.PRETA, agora = 11_000) shouldBe cincoMinutos
    }

    @Test
    fun `deve somar o incremento a quem jogou e passar a vez`() {
        // Brancas gastam 10 s e jogam: ficam com 5 min - 10 s + 3 s
        val depois = novo.iniciar(agora = 0).aposLance(agora = 10_000)

        depois.vez shouldBe Cor.PRETA
        depois.restante(Cor.BRANCA, agora = 20_000) shouldBe cincoMinutos - 7_000
        depois.restante(Cor.PRETA, agora = 20_000) shouldBe cincoMinutos - 10_000
    }

    @Test
    fun `deve parar de contar na pausa e retomar de onde parou`() {
        val pausado = novo.iniciar(agora = 0).pausar(agora = 4_000)

        pausado.restante(Cor.BRANCA, agora = 60_000) shouldBe cincoMinutos - 4_000
        pausado.iniciar(agora = 60_000).restante(Cor.BRANCA, agora = 61_000) shouldBe cincoMinutos - 5_000
    }

    @Test
    fun `deve indicar quem ficou sem tempo e nunca ficar negativo`() {
        val correndo = novo.iniciar(agora = 0)

        correndo.esgotado(agora = cincoMinutos - 1).shouldBeNull()
        correndo.esgotado(agora = cincoMinutos) shouldBe Cor.BRANCA
        correndo.restante(Cor.BRANCA, agora = cincoMinutos * 2) shouldBe 0L
    }

    @Test
    fun `deve passar a vez sem incremento ao desfazer`() {
        val pretasNaVez = novo.iniciar(agora = 0).aposLance(agora = 10_000)

        val desfeito = pretasNaVez.passarPara(Cor.BRANCA, agora = 15_000)

        desfeito.vez shouldBe Cor.BRANCA
        desfeito.restante(Cor.PRETA, agora = 15_000) shouldBe cincoMinutos - 5_000
        desfeito.restante(Cor.BRANCA, agora = 15_000) shouldBe cincoMinutos - 7_000
    }

    @Test
    fun `nao deve existir relogio sem controle de tempo`() {
        assertThrows<IllegalArgumentException> { Relogio.novo(ControleDeTempo.SEM_RELOGIO) }
        ControleDeTempo.doNome("inexistente") shouldBe ControleDeTempo.SEM_RELOGIO
        ControleDeTempo.doNome("DEZ_MAIS_CINCO").incrementoMs shouldBe 5_000L
    }

    @Test
    fun `deve dar vitoria no tempo so a quem ainda pode dar mate`() {
        val encerrar = EncerrarPartida()
        // Brancas só com o rei: se o tempo das pretas acaba, é empate (FIDE 6.9)
        val soRei = requireNotNull(Fen.ler("4k3/8/8/8/8/8/3q4/4K3 w - - 0 1").valorOuNull())
        val estado = EstadoPartida.doHistorico(soRei)

        encerrar(estado, Encerramento.TempoEsgotado(Cor.PRETA)).valorOuNull()?.resultado shouldBe
            ResultadoPartida.Empate(MotivoEmpate.TEMPO_SEM_MATERIAL)
        val vitoria = encerrar(estado, Encerramento.TempoEsgotado(Cor.BRANCA)).valorOuNull()?.resultado
        vitoria shouldBe ResultadoPartida.TempoEsgotado(Cor.BRANCA)
        vitoria?.notacaoPgn shouldBe "0-1"
    }
}

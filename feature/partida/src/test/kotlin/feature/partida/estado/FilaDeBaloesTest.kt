package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.random.Random

/**
 * A fila de balões (passo 49). Critério do passo: em nenhum momento dois balões se sobrepõem, e a
 * recusa sempre aparece.
 */
class FilaDeBaloesTest {
    private val e4 = requireNotNull(Casa.doNome("e4"))

    private fun balao(
        situacao: SituacaoDaFala,
        texto: String = "Bah!",
    ) = BalaoNaTela("${situacao.codigo}.001", texto, e4, situacao)

    @Test
    fun `deve mostrar a fala que chega com a tela vazia`() {
        val fila = FilaDeBaloes().oferecer(balao(SituacaoDaFala.XEQUE))

        fila.atual?.situacao shouldBe SituacaoDaFala.XEQUE
        fila.espera.shouldBeNull()
    }

    @Test
    fun `deve interromper a fala com uma mais importante e fazer a menos importante esperar`() {
        val comDica = FilaDeBaloes().oferecer(balao(SituacaoDaFala.DICA))

        val comAlerta = comDica.oferecer(balao(SituacaoDaFala.ALERTA_AMEACA))
        val comComentario = comAlerta.oferecer(balao(SituacaoDaFala.XEQUE))

        // O alerta (4) interrompe a dica (3), que some; o xeque (1) espera o alerta acabar
        comAlerta.atual?.situacao shouldBe SituacaoDaFala.ALERTA_AMEACA
        comAlerta.espera.shouldBeNull()
        comComentario.atual?.situacao shouldBe SituacaoDaFala.ALERTA_AMEACA
        comComentario.espera?.situacao shouldBe SituacaoDaFala.XEQUE
        comComentario.proximo().atual?.situacao shouldBe SituacaoDaFala.XEQUE
        comComentario
            .proximo()
            .proximo()
            .atual
            .shouldBeNull()
    }

    @Test
    fun `deve guardar na espera so a mais importante`() {
        val fila =
            FilaDeBaloes()
                .oferecer(balao(SituacaoDaFala.RECUSA))
                .oferecer(balao(SituacaoDaFala.RECLAMACAO))
                .oferecer(balao(SituacaoDaFala.XEQUE))

        fila.espera?.situacao shouldBe SituacaoDaFala.RECLAMACAO
    }

    /** Critério: com qualquer sequência de falas, a recusa aparece na hora e só há um balão. */
    @Test
    fun `deve mostrar sempre a recusa na hora, com um balao so, em qualquer sequencia`() {
        val aleatorio = Random(2_026)
        repeat(2_000) {
            var fila = FilaDeBaloes()
            repeat(aleatorio.nextInt(0, 6)) {
                fila = fila.oferecer(balao(SituacaoDaFala.entries.random(aleatorio)))
                if (aleatorio.nextBoolean()) fila = fila.proximo()
            }
            val antesDaRecusa = fila

            fila = fila.oferecer(balao(SituacaoDaFala.RECUSA))

            // A recusa só não passa na frente de outra recusa; aí ela espera a vez dela
            if (antesDaRecusa.atual?.situacao == SituacaoDaFala.RECUSA) {
                fila.espera?.situacao shouldBe SituacaoDaFala.RECUSA
            } else {
                fila.atual?.situacao shouldBe SituacaoDaFala.RECUSA
            }
        }
    }

    @Test
    fun `deve dar tempo de leitura proporcional ao texto, entre 2,5 e 7 segundos`() {
        balao(SituacaoDaFala.XEQUE, "Xeque!").duracaoMs shouldBe 2_500L
        balao(SituacaoDaFala.DICA, "a".repeat(40)).duracaoMs shouldBe 1_200L + 55L * 40
        balao(SituacaoDaFala.DICA, "a".repeat(60)).duracaoMs shouldBe 1_200L + 55L * 60
        balao(SituacaoDaFala.DICA, "a".repeat(500)).duracaoMs shouldBe 7_000L
    }

    /** ADR-007: com o áudio tocando, o balão mostra o que se ouve (passo 50). */
    @Test
    fun `deve mostrar o textoAudio quando o audio toca`() {
        val semAudio =
            BalaoNaTela(
                "gaucho.dica.001",
                "Me bota em é quatro!",
                e4,
                SituacaoDaFala.DICA,
                textoDoAudio = "Me bota ali!",
            )

        semAudio.textoNaTela shouldBe "Me bota em é quatro!"
        semAudio.copy(comAudio = true).textoNaTela shouldBe "Me bota ali!"
    }
}

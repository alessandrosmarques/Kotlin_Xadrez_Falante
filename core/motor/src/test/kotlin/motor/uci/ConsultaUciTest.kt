package io.github.alessandrosmarques.xadrezbruxo.motor.uci

import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.time.Duration.Companion.seconds

/**
 * Comandos montados pela [ConsultaUci] e a validação dos campos, que viram texto na entrada do
 * processo: uma quebra de linha num deles viraria um comando a mais.
 */
class ConsultaUciTest {
    private val inicial = PosicoesConhecidas.INICIAL

    @Test
    fun `deve montar position sem lances e go por profundidade`() {
        val consulta = ConsultaUci(fen = inicial, limite = LimiteBusca.Profundidade(10))

        consulta.comandoPosicao() shouldBe "position fen $inicial"
        consulta.comandoBusca() shouldBe "go depth 10"
    }

    @Test
    fun `deve montar go infinite com searchmoves no fim`() {
        val consulta =
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, lancesProcurados = listOf("e2e4", "a7a8q"))

        consulta.comandoBusca() shouldBe "go infinite searchmoves e2e4 a7a8q"
    }

    @Test
    fun `deve recusar quebra de linha no FEN`() {
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = "$inicial\nquit", limite = LimiteBusca.Infinita)
        }
    }

    @Test
    fun `deve recusar FEN com campos a mais ou a menos`() {
        // Um " moves …" escondido no FEN mudaria a posição no motor (auditoria de 17/11/2026)
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = "$inicial moves e2e4", limite = LimiteBusca.Infinita)
        }
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -", limite = LimiteBusca.Infinita)
        }
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial.replace(" w ", " w  "), limite = LimiteBusca.Infinita)
        }
    }

    @Test
    fun `deve recusar nome de opcao so com espacos ou com espacos repetidos`() {
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, opcoes = mapOf("  " to "1"))
        }
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, opcoes = mapOf("Skill  Level" to "1"))
        }
    }

    @Test
    fun `deve recusar lance fora da notacao UCI`() {
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, lances = listOf("e4"), limite = LimiteBusca.Infinita)
        }
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, lancesProcurados = listOf("e2e4\nquit"))
        }
    }

    @Test
    fun `deve recusar opcao com nome ou valor perigoso`() {
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, opcoes = mapOf("Hash value 1" to "2"))
        }
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, opcoes = mapOf("Hash" to "1\nquit"))
        }
    }

    @Test
    fun `deve recusar limites e prazos que nao sao positivos`() {
        assertThrows<IllegalArgumentException> { LimiteBusca.TempoFixo(0) }
        assertThrows<IllegalArgumentException> { LimiteBusca.Profundidade(0) }
        assertThrows<IllegalArgumentException> {
            ConsultaUci(fen = inicial, limite = LimiteBusca.Infinita, prazo = (-1).seconds)
        }
    }
}

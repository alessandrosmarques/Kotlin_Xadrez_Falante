package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.LimiteBusca
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** Opções UCI de cada tipo de força: todas as chaves, sempre, para nada herdar da consulta anterior. */
class ConsultaDoNivelTest {
    @Test
    fun `deve limitar pelo Skill Level sem limite de Elo`() {
        opcoesDeForca(ForcaIa.Habilidade(0)) shouldBe
            mapOf("MultiPV" to "1", "Skill Level" to "0", "UCI_LimitStrength" to "false", "UCI_Elo" to "1350")
    }

    @Test
    fun `deve limitar pelo Elo com Skill Level no maximo`() {
        opcoesDeForca(ForcaIa.EloLimitado(2300)) shouldBe
            mapOf("MultiPV" to "1", "Skill Level" to "20", "UCI_LimitStrength" to "true", "UCI_Elo" to "2300")
    }

    @Test
    fun `deve desligar todos os limites na forca total`() {
        opcoesDeForca(ForcaIa.Total) shouldBe
            mapOf("MultiPV" to "1", "Skill Level" to "20", "UCI_LimitStrength" to "false", "UCI_Elo" to "1350")
    }

    @Test
    fun `deve pensar o movetime do nivel a partir da posicao e dos lances`() {
        val nivel = NivelIa(3, "adepto", ForcaIa.EloLimitado(1700), movetimeMs = 400, tempoMaximoMs = 500)

        val consulta = consultaDoNivel(nivel, PosicoesConhecidas.INICIAL, listOf("e2e4"))

        consulta.limite shouldBe LimiteBusca.TempoFixo(400)
        consulta.lances shouldBe listOf("e2e4")
        consulta.opcoes["UCI_Elo"] shouldBe "1700"
    }
}

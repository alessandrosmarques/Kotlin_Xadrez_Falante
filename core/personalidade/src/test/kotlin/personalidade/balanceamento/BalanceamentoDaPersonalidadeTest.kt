package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows

/**
 * Os números da personalidade (passo 36): as consultas simples e, critério do passo, um erro claro
 * para cada valor fora da faixa, com o caminho do campo no `balanceamento.json`.
 */
class BalanceamentoDaPersonalidadeTest {
    @Test
    fun `deve aceitar os numeros do doc 05`() {
        val balanceamento =
            BalanceamentoDaPersonalidade(regrasDeConfiancaDoDoc05(), escadaDoDoc05(), tabelaDeXpDoDoc05())

        balanceamento.confianca.inicial shouldBe 60
        balanceamento.sabedoria.niveis.size shouldBe 5
    }

    @Test
    fun `deve achar a faixa do cpl pelos limites de cada faixa`() {
        val regras = regrasDeConfiancaDoDoc05()

        regras.faixaDoCpl(0).pecaMovida shouldBe 3
        regras.faixaDoCpl(10).pecaMovida shouldBe 3
        regras.faixaDoCpl(11).pecaMovida shouldBe 1
        regras.faixaDoCpl(300).pecaMovida shouldBe -5
        // Capivarada: a peça perde 10 e todas as outras 1
        regras.faixaDoCpl(301) shouldBe FaixaDeCpl(null, -10, demais = -1)
    }

    @Test
    fun `deve achar o nivel de sabedoria pelo xp`() {
        val escada = escadaDoDoc05()

        escada.nivelPara(0).id shouldBe "aprendiz"
        escada.nivelPara(99).id shouldBe "aprendiz"
        escada.nivelPara(100).id shouldBe "iniciado"
        escada.nivelPara(1_499).id shouldBe "mago"
        escada.nivelPara(10_000).id shouldBe "arquimago"
    }

    @Test
    fun `deve dar xp de captura pelo valor da peca`() {
        tabelaDeXpDoDoc05().porCaptura(TipoPeca.DAMA) shouldBe 27
        tabelaDeXpDoDoc05().porCaptura(TipoPeca.PEAO) shouldBe 3
    }

    @Test
    fun `deve achar o escopo da dica pelo codigo do arquivo`() {
        EscopoDaDica.doCodigo("propria_peca") shouldBe EscopoDaDica.PROPRIA_PECA
        EscopoDaDica.doCodigo("todos") shouldBe EscopoDaDica.TODOS
        EscopoDaDica.doCodigo("vizinhas") shouldBe null
    }

    /** Critério do passo 36: cada valor fora da faixa dá erro com o caminho do campo. */
    @TestFactory
    fun `deve recusar cada valor fora da faixa com o campo na mensagem`(): List<DynamicTest> =
        (casosDeConfianca() + casosDeSabedoria() + casosDeXp()).mapIndexed { i, (campo, criar) ->
            DynamicTest.dynamicTest("${i + 1}: $campo") {
                val erro = assertThrows<IllegalArgumentException> { criar() }

                erro.message.orEmpty() shouldStartWith "$campo:"
            }
        }

    /** Cada caso: o caminho esperado no começo da mensagem e como criar o valor fora da faixa. */
    private fun casosDeConfianca(): List<Pair<String, () -> Any>> =
        listOf(
            "confianca" to { regrasDeConfiancaDoDoc05().copy(minima = 100) },
            "confianca.inicial" to { regrasDeConfiancaDoDoc05().copy(inicial = 101) },
            "confianca.regressao_entre_partidas" to { regrasDeConfiancaDoDoc05().copy(regressaoEntrePartidas = 1.2) },
            "confianca.peso_lideranca" to { regrasDeConfiancaDoDoc05().copy(pesoDeLideranca = PESOS - TipoPeca.REI) },
            "confianca.peso_lideranca" to
                { regrasDeConfiancaDoDoc05().copy(pesoDeLideranca = PESOS + (TipoPeca.PEAO to 0)) },
            "confianca.peso_da_moral" to { regrasDeConfiancaDoDoc05().copy(pesoDaMoral = -0.1) },
            "confianca.faixas" to { FaixasDeConfianca(leal = 40, neutra = 70, desconfiada = 20) },
            "confianca.faixas" to
                {
                    regrasDeConfiancaDoDoc05().copy(
                        faixas = FaixasDeConfianca(leal = 120, neutra = 40, desconfiada = 20),
                    )
                },
            "confianca.chance_de_reclamar_desconfiada" to { regrasDeConfiancaDoDoc05().copy(chanceDeReclamar = 1.5) },
            "confianca.recusa.base" to { RegrasDeRecusa(-0.1, 0.5, 2.0, 3, 1, 3, -5) },
            "confianca.recusa.fator" to { RegrasDeRecusa(0.6, 0.5, 2.0, 3, 1, 3, -5) },
            "confianca.recusa.expoente" to { RegrasDeRecusa(0.1, 0.5, 0.0, 3, 1, 3, -5) },
            "confianca.recusa.lances_entre_recusas" to { RegrasDeRecusa(0.1, 0.5, 2.0, 0, 1, 3, -5) },
            "confianca.recusa.insistencias" to { RegrasDeRecusa(0.1, 0.5, 2.0, 3, 0, 3, -5) },
            "confianca.recusa.insistencias" to { RegrasDeRecusa(0.1, 0.5, 2.0, 3, 4, 3, -5) },
            "confianca.recusa.ao_ceder" to { RegrasDeRecusa(0.1, 0.5, 2.0, 3, 1, 3, 5) },
            "confianca.por_cpl" to { regrasDeConfiancaDoDoc05().copy(porCpl = listOf(FaixaDeCpl(null, -10))) },
            "confianca.por_cpl" to
                { regrasDeConfiancaDoDoc05().copy(porCpl = listOf(FaixaDeCpl(10, 3), FaixaDeCpl(50, 1))) },
            "confianca.por_cpl" to
                {
                    regrasDeConfiancaDoDoc05().copy(
                        porCpl = listOf(FaixaDeCpl(50, 3), FaixaDeCpl(10, 1), FaixaDeCpl(null, -10)),
                    )
                },
            "confianca.dica" to
                { VariacoesDaDica(4, perdaParaIgnorada = 30, ignorada = -6, diferencaDeRespeito = 30, respeito = 1) },
            "confianca.sacrificio_a_toa.queda_minima_cp" to { SacrificioAToa(0, 2, 2, -6, -2) },
            "confianca.sacrificio_a_toa.lances_depois" to { SacrificioAToa(150, 0, 2, -6, -2) },
            "confianca.sacrificio_a_toa.raio_casas" to { SacrificioAToa(150, 2, 9, -6, -2) },
            "confianca" to { regrasDeConfiancaDoDoc05().copy(fimDaPartida = VariacoesDoFim(150, 2, -5, -8)) },
        )

    private fun casosDeSabedoria(): List<Pair<String, () -> Any>> {
        fun trocar(
            indice: Int,
            troca: (NivelDeSabedoria) -> NivelDeSabedoria,
        ) = EscadaDeSabedoria(escadaDoDoc05().niveis.mapIndexed { i, n -> if (i == indice) troca(n) else n })
        return listOf(
            "sabedoria[1]" to
                { NivelDeSabedoria(1, "Aprendiz", 0, EscopoDaDica.PROPRIA_PECA, 1, 1, AlcanceDaDica.PROPRIO_LANCE) },
            "sabedoria[1]" to
                { NivelDeSabedoria(1, "aprendiz", -5, EscopoDaDica.PROPRIA_PECA, 1, 1, AlcanceDaDica.PROPRIO_LANCE) },
            "sabedoria[1]" to
                { NivelDeSabedoria(1, "aprendiz", 0, EscopoDaDica.PROPRIA_PECA, 0, 1, AlcanceDaDica.PROPRIO_LANCE) },
            "sabedoria[5]" to
                { NivelDeSabedoria(5, "arquimago", 1500, EscopoDaDica.TODOS, 16, 9, AlcanceDaDica.PROPRIO_LANCE) },
            "sabedoria" to { EscadaDeSabedoria(emptyList()) },
            "sabedoria" to { EscadaDeSabedoria(escadaDoDoc05().niveis.drop(1)) },
            "sabedoria[1]" to { trocar(0) { it.copy(xpMinimo = 10) } },
            "sabedoria" to { trocar(1) { it.copy(id = "aprendiz") } },
            "sabedoria[3]" to { trocar(2) { it.copy(xpMinimo = 50) } },
            "sabedoria[3]" to { trocar(2) { it.copy(profundidade = 2) } },
            "sabedoria[4]" to { trocar(3) { it.copy(escopo = EscopoDaDica.PROPRIA_PECA) } },
        )
    }

    private fun casosDeXp(): List<Pair<String, () -> Any>> =
        listOf(
            "xp.capturada" to { tabelaDeXpDoDoc05().copy(capturada = -8) },
            "xp.valor_da_peca" to { tabelaDeXpDoDoc05().copy(valorDaPeca = VALORES + (TipoPeca.REI to 100)) },
            "xp.valor_da_peca" to { tabelaDeXpDoDoc05().copy(valorDaPeca = VALORES + (TipoPeca.DAMA to 0)) },
        )
}

package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows

/** Os números do doc 05, como estão no `balanceamento.json` do app. */
private val PESOS =
    mapOf(
        TipoPeca.PEAO to 1,
        TipoPeca.CAVALO to 3,
        TipoPeca.BISPO to 3,
        TipoPeca.TORRE to 4,
        TipoPeca.DAMA to 6,
        TipoPeca.REI to 6,
    )
private val VALORES =
    mapOf(
        TipoPeca.PEAO to 1,
        TipoPeca.CAVALO to 3,
        TipoPeca.BISPO to 3,
        TipoPeca.TORRE to 5,
        TipoPeca.DAMA to 9,
    )

private fun confianca() =
    RegrasDeConfianca(
        inicial = 60,
        minima = 0,
        maxima = 100,
        regressaoEntrePartidas = 0.2,
        pesoDeLideranca = PESOS,
        pesoDaMoral = 0.3,
        faixas = FaixasDeConfianca(leal = 70, neutra = 40, desconfiada = 20),
        chanceDeReclamar = 0.6,
        recusa = RegrasDeRecusa(base = 0.1, fator = 0.5, expoente = 2.0, lancesEntreRecusas = 3),
        porCpl =
            listOf(
                FaixaDeCpl(10, 3),
                FaixaDeCpl(50, 1),
                FaixaDeCpl(100, -2),
                FaixaDeCpl(300, -5),
                FaixaDeCpl(null, -10, demais = -2),
            ),
        dica =
            VariacoesDaDica(
                seguida = 4,
                perdaParaIgnorada = 100,
                ignorada = -6,
                diferencaDeRespeito = 30,
                respeito = 1,
            ),
        sacrificioAToa = SacrificioAToa(quedaMinima = 150, lancesDepois = 2, raio = 2, vizinhas = -6, demais = -2),
        sacrificioComProposito = 1,
        fimDaPartida = VariacoesDoFim(vitoria = 10, empate = 2, derrota = -5, abandono = -8),
    )

private fun niveis() =
    listOf(
        NivelDeSabedoria(1, "aprendiz", 0, EscopoDaDica.PROPRIA_PECA, 1, 1),
        NivelDeSabedoria(2, "iniciado", 100, EscopoDaDica.PROPRIA_PECA, 4, 1),
        NivelDeSabedoria(3, "adepto", 300, EscopoDaDica.TODOS, 8, 1),
        NivelDeSabedoria(4, "mago", 700, EscopoDaDica.TODOS, 12, 1),
        NivelDeSabedoria(5, "arquimago", 1500, EscopoDaDica.TODOS, 16, 3),
    )

private fun xp() =
    TabelaDeXp(
        participar = 5,
        lance = 2,
        capturaPorValor = 3,
        valorDaPeca = VALORES,
        xeque = 5,
        xequeMate = 30,
        dicaSeguida = 6,
        capturada = 8,
        sobreviver = 15,
        vitoria = 20,
        empate = 8,
        promocao = 25,
    )

/**
 * Os números da personalidade (passo 36): as consultas simples e, critério do passo, um erro claro
 * para cada valor fora da faixa, com o caminho do campo no `balanceamento.json`.
 */
class BalanceamentoDaPersonalidadeTest {
    @Test
    fun `deve aceitar os numeros do doc 05`() {
        val balanceamento = BalanceamentoDaPersonalidade(confianca(), EscadaDeSabedoria(niveis()), xp())

        balanceamento.confianca.inicial shouldBe 60
        balanceamento.sabedoria.niveis.size shouldBe 5
    }

    @Test
    fun `deve achar a faixa do cpl pelos limites de cada faixa`() {
        val regras = confianca()

        regras.faixaDoCpl(0).pecaMovida shouldBe 3
        regras.faixaDoCpl(10).pecaMovida shouldBe 3
        regras.faixaDoCpl(11).pecaMovida shouldBe 1
        regras.faixaDoCpl(300).pecaMovida shouldBe -5
        // Capivarada: a peça perde 10 e todas as outras 2
        regras.faixaDoCpl(301) shouldBe FaixaDeCpl(null, -10, demais = -2)
    }

    @Test
    fun `deve achar o nivel de sabedoria pelo xp`() {
        val escada = EscadaDeSabedoria(niveis())

        escada.nivelPara(0).id shouldBe "aprendiz"
        escada.nivelPara(99).id shouldBe "aprendiz"
        escada.nivelPara(100).id shouldBe "iniciado"
        escada.nivelPara(1_499).id shouldBe "mago"
        escada.nivelPara(10_000).id shouldBe "arquimago"
    }

    @Test
    fun `deve dar xp de captura pelo valor da peca`() {
        xp().porCaptura(TipoPeca.DAMA) shouldBe 27
        xp().porCaptura(TipoPeca.PEAO) shouldBe 3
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
            "confianca" to { confianca().copy(minima = 100) },
            "confianca.inicial" to { confianca().copy(inicial = 101) },
            "confianca.regressao_entre_partidas" to { confianca().copy(regressaoEntrePartidas = 1.2) },
            "confianca.peso_lideranca" to { confianca().copy(pesoDeLideranca = PESOS - TipoPeca.REI) },
            "confianca.peso_lideranca" to { confianca().copy(pesoDeLideranca = PESOS + (TipoPeca.PEAO to 0)) },
            "confianca.peso_da_moral" to { confianca().copy(pesoDaMoral = -0.1) },
            "confianca.faixas" to { FaixasDeConfianca(leal = 40, neutra = 70, desconfiada = 20) },
            "confianca.faixas" to
                { confianca().copy(faixas = FaixasDeConfianca(leal = 120, neutra = 40, desconfiada = 20)) },
            "confianca.chance_de_reclamar_desconfiada" to { confianca().copy(chanceDeReclamar = 1.5) },
            "confianca.recusa.base" to { RegrasDeRecusa(-0.1, 0.5, 2.0, 3) },
            "confianca.recusa.fator" to { RegrasDeRecusa(0.6, 0.5, 2.0, 3) },
            "confianca.recusa.expoente" to { RegrasDeRecusa(0.1, 0.5, 0.0, 3) },
            "confianca.recusa.lances_entre_recusas" to { RegrasDeRecusa(0.1, 0.5, 2.0, 0) },
            "confianca.por_cpl" to { confianca().copy(porCpl = listOf(FaixaDeCpl(null, -10))) },
            "confianca.por_cpl" to { confianca().copy(porCpl = listOf(FaixaDeCpl(10, 3), FaixaDeCpl(50, 1))) },
            "confianca.por_cpl" to
                { confianca().copy(porCpl = listOf(FaixaDeCpl(50, 3), FaixaDeCpl(10, 1), FaixaDeCpl(null, -10))) },
            "confianca.dica" to
                { VariacoesDaDica(4, perdaParaIgnorada = 30, ignorada = -6, diferencaDeRespeito = 30, respeito = 1) },
            "confianca.sacrificio_a_toa.queda_minima_cp" to { SacrificioAToa(0, 2, 2, -6, -2) },
            "confianca.sacrificio_a_toa.lances_depois" to { SacrificioAToa(150, 0, 2, -6, -2) },
            "confianca.sacrificio_a_toa.raio_casas" to { SacrificioAToa(150, 2, 9, -6, -2) },
            "confianca" to { confianca().copy(fimDaPartida = VariacoesDoFim(150, 2, -5, -8)) },
        )

    private fun casosDeSabedoria(): List<Pair<String, () -> Any>> {
        fun trocar(
            indice: Int,
            troca: (NivelDeSabedoria) -> NivelDeSabedoria,
        ) = EscadaDeSabedoria(niveis().mapIndexed { i, n -> if (i == indice) troca(n) else n })
        return listOf(
            "sabedoria[1]" to { NivelDeSabedoria(1, "Aprendiz", 0, EscopoDaDica.PROPRIA_PECA, 1, 1) },
            "sabedoria[1]" to { NivelDeSabedoria(1, "aprendiz", -5, EscopoDaDica.PROPRIA_PECA, 1, 1) },
            "sabedoria[1]" to { NivelDeSabedoria(1, "aprendiz", 0, EscopoDaDica.PROPRIA_PECA, 0, 1) },
            "sabedoria[5]" to { NivelDeSabedoria(5, "arquimago", 1500, EscopoDaDica.TODOS, 16, 9) },
            "sabedoria" to { EscadaDeSabedoria(emptyList()) },
            "sabedoria" to { EscadaDeSabedoria(niveis().drop(1)) },
            "sabedoria[1]" to { trocar(0) { it.copy(xpMinimo = 10) } },
            "sabedoria" to { trocar(1) { it.copy(id = "aprendiz") } },
            "sabedoria[3]" to { trocar(2) { it.copy(xpMinimo = 50) } },
            "sabedoria[3]" to { trocar(2) { it.copy(profundidade = 2) } },
            "sabedoria[4]" to { trocar(3) { it.copy(escopo = EscopoDaDica.PROPRIA_PECA) } },
        )
    }

    private fun casosDeXp(): List<Pair<String, () -> Any>> =
        listOf(
            "xp.capturada" to { xp().copy(capturada = -8) },
            "xp.valor_da_peca" to { xp().copy(valorDaPeca = VALORES + (TipoPeca.REI to 100)) },
            "xp.valor_da_peca" to { xp().copy(valorDaPeca = VALORES + (TipoPeca.DAMA to 0)) },
        )
}

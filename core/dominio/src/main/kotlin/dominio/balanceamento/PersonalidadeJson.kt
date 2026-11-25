package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.AlcanceDaDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.DicaEspontanea
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.EscadaDeSabedoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.EscopoDaDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.FaixaDeCpl
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.FaixasDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.NivelDeSabedoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.RegrasDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.RegrasDeRecusa
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.SacrificioAToa
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.TabelaDeXp
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.VariacoesDaDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.VariacoesDoFim
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A seção `personalidade` do `balanceamento.json` como está no disco (passo 36). Os nomes seguem o
 * doc 05; a conversão monta os tipos do `:core:personalidade`, que validam as próprias faixas.
 */
@Serializable
internal data class PersonalidadeJson(
    val confianca: ConfiancaJson,
    val sabedoria: List<NivelDeSabedoriaJson>,
    val xp: XpJson,
) {
    /**
     * Os tipos do `:core:personalidade`.
     *
     * @throws IllegalArgumentException com o caminho do campo, se um valor está fora da faixa.
     */
    fun converter(): BalanceamentoDaPersonalidade =
        BalanceamentoDaPersonalidade(
            confianca.converter(),
            EscadaDeSabedoria(sabedoria.map { it.converter() }),
            xp.converter(),
        )
}

@Serializable
internal data class ConfiancaJson(
    val inicial: Int,
    val minima: Int,
    val maxima: Int,
    @SerialName("regressao_entre_partidas") val regressaoEntrePartidas: Double,
    @SerialName("peso_lideranca") val pesoLideranca: Map<String, Int>,
    @SerialName("peso_da_moral") val pesoDaMoral: Double,
    val faixas: FaixasJson,
    @SerialName("chance_de_reclamar_desconfiada") val chanceDeReclamar: Double,
    val recusa: RecusaJson,
    @SerialName("por_cpl") val porCpl: List<FaixaDeCplJson>,
    val dica: DicaJson,
    @SerialName("sacrificio_a_toa") val sacrificioAToa: SacrificioAToaJson,
    @SerialName("sacrificio_com_proposito") val sacrificioComProposito: Int,
    @SerialName("fim_da_partida") val fimDaPartida: FimDaPartidaJson,
    @SerialName("dica_espontanea") val dicaEspontanea: DicaEspontaneaJson,
) {
    fun converter() =
        RegrasDeConfianca(
            inicial = inicial,
            minima = minima,
            maxima = maxima,
            regressaoEntrePartidas = regressaoEntrePartidas,
            pesoDeLideranca = porTipo(pesoLideranca, "confianca.peso_lideranca"),
            pesoDaMoral = pesoDaMoral,
            faixas = FaixasDeConfianca(faixas.leal, faixas.neutra, faixas.desconfiada),
            chanceDeReclamar = chanceDeReclamar,
            recusa = recusa.converter(),
            porCpl = porCpl.map { FaixaDeCpl(it.ate, it.pecaMovida, it.demais) },
            dica =
                VariacoesDaDica(
                    dica.seguida,
                    dica.perdaParaIgnorada,
                    dica.ignorada,
                    dica.diferencaDeRespeito,
                    dica.respeito,
                ),
            sacrificioAToa =
                SacrificioAToa(
                    sacrificioAToa.quedaMinima,
                    sacrificioAToa.lancesDepois,
                    sacrificioAToa.raio,
                    sacrificioAToa.vizinhas,
                    sacrificioAToa.demais,
                ),
            sacrificioComProposito = sacrificioComProposito,
            fimDaPartida =
                VariacoesDoFim(
                    fimDaPartida.vitoria,
                    fimDaPartida.empate,
                    fimDaPartida.derrota,
                    fimDaPartida.abandono,
                ),
            dicaEspontanea = DicaEspontanea(dicaEspontanea.leal, dicaEspontanea.neutra),
        )
}

@Serializable
internal data class FaixasJson(
    val leal: Int,
    val neutra: Int,
    val desconfiada: Int,
)

@Serializable
internal data class RecusaJson(
    val base: Double,
    val fator: Double,
    val expoente: Double,
    @SerialName("lances_entre_recusas") val lancesEntreRecusas: Int,
    val insistencias: InsistenciasJson,
    @SerialName("ao_ceder") val aoCeder: Int,
) {
    fun converter() =
        RegrasDeRecusa(base, fator, expoente, lancesEntreRecusas, insistencias.minima, insistencias.maxima, aoCeder)
}

@Serializable
internal data class InsistenciasJson(
    val minima: Int,
    val maxima: Int,
)

@Serializable
internal data class FaixaDeCplJson(
    val ate: Int? = null,
    @SerialName("peca_movida") val pecaMovida: Int,
    val demais: Int = 0,
)

@Serializable
internal data class DicaEspontaneaJson(
    val leal: Double,
    val neutra: Double,
)

@Serializable
internal data class DicaJson(
    val seguida: Int,
    @SerialName("ignorada_perda_minima_cp") val perdaParaIgnorada: Int,
    val ignorada: Int,
    @SerialName("respeito_diferenca_maxima_cp") val diferencaDeRespeito: Int,
    val respeito: Int,
)

@Serializable
internal data class SacrificioAToaJson(
    @SerialName("queda_minima_cp") val quedaMinima: Int,
    @SerialName("lances_depois") val lancesDepois: Int,
    @SerialName("raio_casas") val raio: Int,
    val vizinhas: Int,
    val demais: Int,
)

@Serializable
internal data class FimDaPartidaJson(
    val vitoria: Int,
    val empate: Int,
    val derrota: Int,
    val abandono: Int,
)

@Serializable
internal data class NivelDeSabedoriaJson(
    val nivel: Int,
    val id: String,
    @SerialName("xp_minimo") val xpMinimo: Int,
    @SerialName("dica_escopo") val escopo: String,
    @SerialName("dica_profundidade") val profundidade: Int,
    @SerialName("dica_multipv") val multipv: Int,
    @SerialName("dica_alcance") val alcance: String,
) {
    fun converter(): NivelDeSabedoria {
        val escopoLido =
            requireNotNull(EscopoDaDica.doCodigo(escopo)) {
                "sabedoria[$nivel].dica_escopo: use ${EscopoDaDica.entries.joinToString(
                    " ou ",
                ) { it.codigo }}, não '$escopo'"
            }
        val alcanceLido =
            requireNotNull(AlcanceDaDica.doCodigo(alcance)) {
                "sabedoria[$nivel].dica_alcance: use ${AlcanceDaDica.entries.joinToString(
                    " ou ",
                ) { it.codigo }}, não '$alcance'"
            }
        return NivelDeSabedoria(nivel, id, xpMinimo, escopoLido, profundidade, multipv, alcanceLido)
    }
}

@Serializable
internal data class XpJson(
    val participar: Int,
    val lance: Int,
    @SerialName("captura_por_valor") val capturaPorValor: Int,
    @SerialName("valor_da_peca") val valorDaPeca: Map<String, Int>,
    val xeque: Int,
    @SerialName("xeque_mate") val xequeMate: Int,
    @SerialName("dica_seguida") val dicaSeguida: Int,
    val capturada: Int,
    val sobreviver: Int,
    val vitoria: Int,
    val empate: Int,
    val promocao: Int,
) {
    fun converter() =
        TabelaDeXp(
            participar = participar,
            lance = lance,
            capturaPorValor = capturaPorValor,
            valorDaPeca = porTipo(valorDaPeca, "xp.valor_da_peca"),
            xeque = xeque,
            xequeMate = xequeMate,
            dicaSeguida = dicaSeguida,
            capturada = capturada,
            sobreviver = sobreviver,
            vitoria = vitoria,
            empate = empate,
            promocao = promocao,
        )
}

/** Nome da peça no arquivo (`peao`, `cavalo`…), sem acento, para cada [TipoPeca]. */
private val NOME_DO_TIPO = TipoPeca.entries.associateBy { it.name.lowercase() }

/** As chaves `peao`, `cavalo`… como [TipoPeca]; nome desconhecido é erro com o [campo]. */
private fun porTipo(
    valores: Map<String, Int>,
    campo: String,
): Map<TipoPeca, Int> =
    valores.mapKeys { (nome, _) ->
        requireNotNull(
            NOME_DO_TIPO[nome],
        ) { "$campo: peça desconhecida '$nome' (use ${NOME_DO_TIPO.keys.joinToString()})" }
    }

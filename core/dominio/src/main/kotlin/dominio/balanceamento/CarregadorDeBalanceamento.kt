package io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ConfiguracaoCpl
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.ForcaIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.ouSenao
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

/** Onde o arquivo fica no classpath (recurso Java de `:core:dominio`, empacotado no APK). */
const val RECURSO_DO_BALANCEAMENTO = "/balanceamento.json"

/** Id de nível: kebab-case sem acento (doc 15 §2). */
private val ID_KEBAB = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/** Maior tempo de pensar aceito por lance: acima disso o RNF-04 (2 s) já não tem como valer. */
private const val MOVETIME_MAXIMO_MS = 10_000L

/** Faixa da profundidade da análise: acima de 30 nenhum celular responde a tempo. */
private val PROFUNDIDADES_DO_CPL = 1..30

/** O critério do passo 34 é a análise em menos de 1 s, em média. */
private val TEMPOS_ALVO_DO_CPL = 50L..1_000L

/** Lê e valida o `balanceamento.json` (doc 15 §10). */
object CarregadorDeBalanceamento {
    // Campo a mais é erro de digitação de quem editou o arquivo, não algo a ignorar
    private val json = Json { ignoreUnknownKeys = false }

    /** Lê o arquivo do classpath. */
    fun doRecurso(): Resultado<Balanceamento, ErroBalanceamento> {
        val recurso = CarregadorDeBalanceamento::class.java.getResource(RECURSO_DO_BALANCEAMENTO)
        return if (recurso == null) {
            Resultado.Falha(ErroBalanceamento.ArquivoAusente(RECURSO_DO_BALANCEAMENTO))
        } else {
            ler(recurso.readText(Charsets.UTF_8))
        }
    }

    /**
     * Lê o [texto] do arquivo e valida faixas, a ordem da escada da IA, a análise dos lances e os
     * números da personalidade (doc 05).
     */
    fun ler(texto: String): Resultado<Balanceamento, ErroBalanceamento> =
        montar(decodificar(texto).ouSenao { return it })

    private fun montar(arquivo: ArquivoJson): Resultado<Balanceamento, ErroBalanceamento> {
        val niveis = niveisDa(arquivo)
        val cpl = converterCpl(arquivo.cpl)
        val personalidade = converterPersonalidade(arquivo.personalidade)
        // O primeiro erro, na ordem do arquivo; sem erro, as três partes são Sucesso
        return when {
            niveis is Resultado.Falha -> {
                niveis
            }

            cpl is Resultado.Falha -> {
                cpl
            }

            personalidade is Resultado.Falha -> {
                personalidade
            }

            erroDasFalas(arquivo.falas) != null -> {
                Resultado.Falha(ErroBalanceamento.ForaDaFaixa("falas", requireNotNull(erroDasFalas(arquivo.falas))))
            }

            else -> {
                Resultado.Sucesso(
                    Balanceamento(
                        (niveis as Resultado.Sucesso).valor,
                        (cpl as Resultado.Sucesso).valor,
                        (personalidade as Resultado.Sucesso).valor,
                        BalanceamentoDasFalas(
                            arquivo.falas.chanceDeComentarOLance,
                            arquivo.falas.limiteDaVozDoJogadorMs,
                        ),
                    ),
                )
            }
        }
    }

    /** O que está fora da faixa na seção `falas`, ou `null` se está tudo certo. */
    private fun erroDasFalas(falas: FalasJson): String? =
        when {
            falas.chanceDeComentarOLance !in 0.0..1.0 -> {
                "chance_de_comentar_o_lance fora de 0..1: ${falas.chanceDeComentarOLance}"
            }

            falas.limiteDaVozDoJogadorMs !in LIMITES_DA_VOZ_MS -> {
                "limite_da_voz_do_jogador_ms fora de 1000..30000: ${falas.limiteDaVozDoJogadorMs}"
            }

            else -> {
                null
            }
        }

    private fun niveisDa(arquivo: ArquivoJson): Resultado<List<NivelIa>, ErroBalanceamento> {
        val niveis = arquivo.niveisIa.map { converter(it).ouSenao { falha -> return falha } }
        val erro = validarEscada(niveis)
        return if (erro == null) Resultado.Sucesso(niveis) else Resultado.Falha(erro)
    }

    /** Os tipos do `:core:personalidade` validam as faixas; a mensagem já traz o caminho do campo. */
    private fun converterPersonalidade(
        personalidade: PersonalidadeJson,
    ): Resultado<BalanceamentoDaPersonalidade, ErroBalanceamento> =
        try {
            Resultado.Sucesso(personalidade.converter())
        } catch (foraDaFaixa: IllegalArgumentException) {
            Resultado.Falha(ErroBalanceamento.ForaDaFaixa("personalidade", foraDaFaixa.message.orEmpty()))
        }

    private fun converterCpl(cpl: CplJson): Resultado<ConfiguracaoCpl, ErroBalanceamento> {
        val profundidades = listOf(cpl.profundidadeMinima, cpl.profundidadeInicial, cpl.profundidadeMaxima)
        val problema =
            when {
                profundidades.any { it !in PROFUNDIDADES_DO_CPL } -> {
                    "profundidades fora de $PROFUNDIDADES_DO_CPL: $profundidades"
                }

                profundidades != profundidades.sorted() -> {
                    "use profundidade_minima ≤ profundidade_inicial ≤ profundidade_maxima"
                }

                cpl.tempoAlvoMs !in TEMPOS_ALVO_DO_CPL -> {
                    "tempo_alvo_ms fora de $TEMPOS_ALVO_DO_CPL: ${cpl.tempoAlvoMs}"
                }

                else -> {
                    null
                }
            }
        if (problema != null) return Resultado.Falha(ErroBalanceamento.ForaDaFaixa("cpl", problema))
        return Resultado.Sucesso(
            ConfiguracaoCpl(cpl.profundidadeInicial, cpl.profundidadeMinima, cpl.profundidadeMaxima, cpl.tempoAlvoMs),
        )
    }

    private fun decodificar(texto: String): Resultado<ArquivoJson, ErroBalanceamento> =
        try {
            Resultado.Sucesso(json.decodeFromString<ArquivoJson>(texto))
        } catch (invalido: IllegalArgumentException) {
            // A SerializationException do kotlinx é uma IllegalArgumentException: pega as duas
            Resultado.Falha(ErroBalanceamento.JsonInvalido(invalido.message ?: invalido.toString()))
        }

    private fun converter(nivel: NivelJson): Resultado<NivelIa, ErroBalanceamento> {
        val campo = "niveis_ia[${nivel.numero}]"
        val problema = problemaDeFaixa(nivel)
        if (problema != null) return Resultado.Falha(ErroBalanceamento.ForaDaFaixa(campo, problema))
        return try {
            Resultado.Sucesso(NivelIa(nivel.numero, nivel.id, forcaDe(nivel), nivel.movetimeMs, nivel.tempoMaximoMs))
        } catch (foraDaFaixa: IllegalArgumentException) {
            // As faixas do Skill Level e do UCI_Elo moram no ForcaIa; a mensagem dele diz qual
            Resultado.Falha(ErroBalanceamento.ForaDaFaixa(campo, foraDaFaixa.message.orEmpty()))
        }
    }

    private fun problemaDeFaixa(nivel: NivelJson): String? =
        when {
            !ID_KEBAB.matches(nivel.id) -> {
                "id fora do kebab-case: '${nivel.id}'"
            }

            nivel.skillLevel != null && nivel.uciElo != null -> {
                "use skill_level ou uci_elo, não os dois"
            }

            nivel.movetimeMs !in 1..MOVETIME_MAXIMO_MS -> {
                "movetime_ms fora de 1..$MOVETIME_MAXIMO_MS: ${nivel.movetimeMs}"
            }

            nivel.tempoMaximoMs < nivel.movetimeMs -> {
                "tempo_maximo_ms menor que o movetime_ms"
            }

            else -> {
                null
            }
        }

    private fun forcaDe(nivel: NivelJson): ForcaIa =
        when {
            nivel.skillLevel != null -> ForcaIa.Habilidade(nivel.skillLevel)
            nivel.uciElo != null -> ForcaIa.EloLimitado(nivel.uciElo)
            else -> ForcaIa.Total
        }

    /**
     * A escada precisa ser numerada 1, 2, 3…, sem id repetido, com força e tempo que nunca
     * diminuem e só a última em força total. Pegou o erro do doc 07 original, em que o
     * `Skill Level 3` do Iniciado (≈ Elo 1690) era mais forte que o Elo 1400 do Adepto.
     */
    private fun validarEscada(niveis: List<NivelIa>): ErroBalanceamento? {
        val problema =
            when {
                niveis.isEmpty() -> "sem níveis"
                niveis.map { it.numero } != (1..niveis.size).toList() -> "numere os níveis 1, 2, 3… em ordem"
                niveis.map { it.id }.toSet().size != niveis.size -> "id repetido"
                niveis.dropLast(1).any { it.forca == ForcaIa.Total } -> "só o último nível pode ter força total"
                else -> primeiroDegrauFora(niveis)
            }
        return problema?.let { ErroBalanceamento.EscadaDaIaFora(it) }
    }

    private fun duasCasas(valor: Double): String = "%.2f".format(Locale.ROOT, valor)

    private fun primeiroDegrauFora(niveis: List<NivelIa>): String? =
        niveis.zipWithNext().firstNotNullOfOrNull { (abaixo, acima) ->
            val forcaAbaixo = abaixo.forca.habilidadeEquivalente()
            val forcaAcima = acima.forca.habilidadeEquivalente()
            when {
                forcaAcima <= forcaAbaixo -> {
                    "o nível ${acima.numero} (${acima.id}, Skill Level ≈ ${duasCasas(forcaAcima)}) não é " +
                        "mais forte que o ${abaixo.numero} (${abaixo.id}, ≈ ${duasCasas(forcaAbaixo)})"
                }

                acima.movetimeMs < abaixo.movetimeMs -> {
                    "o nível ${acima.numero} (${acima.id}) pensa menos que o ${abaixo.numero} (${abaixo.id})"
                }

                else -> {
                    null
                }
            }
        }
}

/** O arquivo como está no disco. */
@Serializable
private data class ArquivoJson(
    @SerialName("_sobre") val sobre: String = "",
    @SerialName("niveis_ia") val niveisIa: List<NivelJson>,
    val cpl: CplJson,
    val personalidade: PersonalidadeJson,
    val falas: FalasJson,
)

/** De 1 s a 30 s: menos que isso não cabe uma fala; mais, a gravação vira discurso. */
private val LIMITES_DA_VOZ_MS = 1_000L..30_000L

/** A seção `falas` como está no disco (02/12/2026). */
@Serializable
private data class FalasJson(
    @SerialName("_sobre") val sobre: String = "",
    @SerialName("chance_de_comentar_o_lance") val chanceDeComentarOLance: Double,
    @SerialName("limite_da_voz_do_jogador_ms") val limiteDaVozDoJogadorMs: Long,
)

/** A seção `cpl` como está no disco. */
@Serializable
private data class CplJson(
    @SerialName("profundidade_inicial") val profundidadeInicial: Int,
    @SerialName("profundidade_minima") val profundidadeMinima: Int,
    @SerialName("profundidade_maxima") val profundidadeMaxima: Int,
    @SerialName("tempo_alvo_ms") val tempoAlvoMs: Long,
)

/** Um nível como está no disco. */
@Serializable
private data class NivelJson(
    val numero: Int,
    val id: String,
    @SerialName("skill_level") val skillLevel: Int? = null,
    @SerialName("uci_elo") val uciElo: Int? = null,
    @SerialName("movetime_ms") val movetimeMs: Long,
    @SerialName("tempo_maximo_ms") val tempoMaximoMs: Long,
)

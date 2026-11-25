package io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade

import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Versão do formato gravado; mudou o formato, sobe e trata a anterior em [FormatoDaPersonalidade.ler]. */
private const val VERSAO_DO_FORMATO = 1

private const val BRANCAS = "brancas"
private const val PRETAS = "pretas"

/**
 * A [PersonalidadeDaPartida] como texto para o banco (passo 42, doc 08), com códigos estáveis:
 * cor em português, personagem pelo código do elenco (`rei-e1`), tipo de registro por nome fixo.
 * Nada usa o nome de uma constante Kotlin, para renomear no código não estragar o que já foi
 * gravado.
 */
object FormatoDaPersonalidade {
    private val json = Json { ignoreUnknownKeys = false }

    /** O texto para gravar. */
    fun escrever(personalidade: PersonalidadeDaPartida): String =
        json.encodeToString(
            PersonalidadeJson.serializer(),
            PersonalidadeJson(VERSAO_DO_FORMATO, personalidade.lados.map(::ladoParaJson)),
        )

    /**
     * A personalidade gravada, ou `null` se o texto não é desta versão ou está corrompido (a
     * partida abre com uma personalidade nova em vez de travar).
     */
    fun ler(texto: String): PersonalidadeDaPartida? =
        try {
            json
                .decodeFromString(PersonalidadeJson.serializer(), texto)
                .takeIf { it.versao == VERSAO_DO_FORMATO }
                ?.let { lido -> PersonalidadeDaPartida(lido.lados.map(::ladoDoJson)) }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            // Personagem, cor ou valor fora do que o domínio aceita
            null
        }

    private fun ladoParaJson(lado: LadoDaPartida) =
        LadoJson(codigoDa(lado.cor), lado.salvar, exercitoParaJson(lado.inicio), lado.registros.map(::registroParaJson))

    private fun ladoDoJson(lado: LadoJson) =
        LadoDaPartida(corDo(lado.cor), exercitoDoJson(lado.inicio), lado.registros.map(::registroDoJson), lado.salvar)

    private fun exercitoParaJson(exercito: ExercitoSalvo) =
        ExercitoJson(
            exercito.confianca.valores.mapKeys { it.key.codigo },
            exercito.xp.valores.mapKeys { it.key.codigo },
        )

    private fun exercitoDoJson(exercito: ExercitoJson) =
        ExercitoSalvo(
            ConfiancaDoExercito(exercito.confianca.mapKeys { personagem(it.key) }),
            XpDoExercito(exercito.xp.mapKeys { personagem(it.key) }),
        )

    private fun registroParaJson(registro: Registro): RegistroJson =
        when (registro) {
            is Registro.LanceAnalisado -> {
                RegistroJson(
                    TIPO_LANCE,
                    registro.ply,
                    melhor = registro.melhor,
                    jogado = registro.jogado,
                )
            }

            is Registro.DicaMostrada -> {
                RegistroJson(
                    TIPO_DICA,
                    registro.ply,
                    quem = registro.quem.codigo,
                    lance = registro.lance,
                )
            }

            is Registro.DicaAvaliada -> {
                RegistroJson(TIPO_DICA_AVALIADA, registro.ply, cpl = registro.cpl)
            }

            is Registro.Recusa -> {
                RegistroJson(TIPO_RECUSA, registro.ply, quem = registro.quem.codigo)
            }

            is Registro.Insistencia -> {
                RegistroJson(TIPO_INSISTENCIA, registro.ply, quem = registro.quem.codigo)
            }
        }

    private fun registroDoJson(registro: RegistroJson): Registro =
        when (registro.tipo) {
            TIPO_LANCE -> {
                Registro.LanceAnalisado(
                    registro.ply,
                    requireNotNull(registro.melhor),
                    requireNotNull(registro.jogado),
                )
            }

            TIPO_DICA -> {
                Registro.DicaMostrada(
                    registro.ply,
                    personagem(requireNotNull(registro.quem)),
                    requireNotNull(registro.lance),
                )
            }

            TIPO_DICA_AVALIADA -> {
                Registro.DicaAvaliada(registro.ply, requireNotNull(registro.cpl))
            }

            TIPO_RECUSA -> {
                Registro.Recusa(registro.ply, personagem(requireNotNull(registro.quem)))
            }

            TIPO_INSISTENCIA -> {
                Registro.Insistencia(registro.ply, personagem(requireNotNull(registro.quem)))
            }

            else -> {
                throw IllegalArgumentException("registro desconhecido: ${registro.tipo}")
            }
        }

    private fun personagem(codigo: String): IdPersonagem =
        requireNotNull(IdPersonagem.doCodigo(codigo)) {
            "personagem desconhecido: $codigo"
        }

    private fun codigoDa(cor: Cor): String = if (cor == Cor.BRANCA) BRANCAS else PRETAS

    private fun corDo(codigo: String): Cor =
        when (codigo) {
            BRANCAS -> Cor.BRANCA
            PRETAS -> Cor.PRETA
            else -> throw IllegalArgumentException("cor desconhecida: $codigo")
        }

    private const val TIPO_LANCE = "lance"
    private const val TIPO_DICA = "dica"
    private const val TIPO_DICA_AVALIADA = "dica_avaliada"
    private const val TIPO_RECUSA = "recusa"
    private const val TIPO_INSISTENCIA = "insistencia"
}

@Serializable
private data class PersonalidadeJson(
    @SerialName("v") val versao: Int,
    val lados: List<LadoJson>,
)

@Serializable
private data class LadoJson(
    val cor: String,
    val salvar: Boolean,
    val inicio: ExercitoJson,
    val registros: List<RegistroJson>,
)

@Serializable
private data class ExercitoJson(
    val confianca: Map<String, Int>,
    val xp: Map<String, Int>,
)

@Serializable
private data class RegistroJson(
    val tipo: String,
    val ply: Int,
    val melhor: Int? = null,
    val jogado: Int? = null,
    val quem: String? = null,
    val lance: String? = null,
    val cpl: Int? = null,
)

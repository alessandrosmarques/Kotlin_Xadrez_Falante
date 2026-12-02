package io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Onde os catálogos ficam no classpath (ADR-008). */
const val PASTA_DOS_CATALOGOS = "/catalogo"

private const val SOTAQUES = "sotaques.json"
private const val TEMPERAMENTOS = "temperamentos.json"
private const val ELENCO = "elenco.json"

/** Id de catálogo: kebab-case sem acento (doc 15 §2). */
private val ID_KEBAB = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/** Locale de voz estrangeira (`it-IT`, `en-GB`). */
private val LOCALE = Regex("[a-z]{2}-[A-Z]{2}")

/** Um erro no meio da validação; o carregador o devolve como [Resultado.Falha]. */
private class FalhaDeCatalogo(
    val erro: ErroCatalogo,
    causa: Throwable? = null,
) : Exception(erro.mensagem, causa)

/** Interrompe a validação com o [erro]; o carregador o devolve como [Resultado.Falha]. */
private fun falhar(erro: ErroCatalogo): Nothing = throw FalhaDeCatalogo(erro)

/**
 * Lê e valida os catálogos de sotaque e temperamento e o elenco (passo 37, ADR-008, doc 15 §10):
 * ids únicos em kebab-case, códigos conhecidos, os 16 personagens exatos e, no fim, que todo
 * `sotaque_id` e `temperamento_id` do elenco existe e está ativo. Campo desconhecido é erro.
 */
object CarregadorDeCatalogos {
    private val json = Json { ignoreUnknownKeys = false }

    /** Lê os três arquivos do classpath. */
    fun doRecurso(): Resultado<Catalogos, ErroCatalogo> {
        val textos =
            listOf(SOTAQUES, TEMPERAMENTOS, ELENCO).map { arquivo ->
                val caminho = "$PASTA_DOS_CATALOGOS/$arquivo"
                CarregadorDeCatalogos::class.java.getResource(caminho)?.readText(Charsets.UTF_8)
                    ?: return Resultado.Falha(ErroCatalogo.ArquivoAusente(caminho))
            }
        return ler(textos[0], textos[1], textos[2])
    }

    /** Lê o texto dos três arquivos e valida cada um e as referências entre eles. */
    fun ler(
        sotaques: String,
        temperamentos: String,
        elenco: String,
    ): Resultado<Catalogos, ErroCatalogo> =
        try {
            val sotaquesLidos = decodificar<SotaquesJson>(sotaques, SOTAQUES).sotaques.let(::converterSotaques)
            val temperamentosLidos =
                decodificar<TemperamentosJson>(
                    temperamentos,
                    TEMPERAMENTOS,
                ).temperamentos.let(::converterTemperamentos)
            val elencoLido =
                converterElenco(decodificar<ElencoJson>(elenco, ELENCO).personagens, sotaquesLidos, temperamentosLidos)
            Resultado.Sucesso(Catalogos(sotaquesLidos, temperamentosLidos, elencoLido))
        } catch (falha: FalhaDeCatalogo) {
            Resultado.Falha(falha.erro)
        }

    private inline fun <reified T> decodificar(
        texto: String,
        arquivo: String,
    ): T =
        try {
            json.decodeFromString<T>(texto)
        } catch (invalido: IllegalArgumentException) {
            // A SerializationException do kotlinx é uma IllegalArgumentException: pega as duas
            throw FalhaDeCatalogo(ErroCatalogo.JsonInvalido(arquivo, invalido.message ?: invalido.toString()), invalido)
        }

    private fun exigir(
        condicao: Boolean,
        arquivo: String,
        detalhe: () -> String,
    ) {
        if (!condicao) falhar(ErroCatalogo.Invalido(arquivo, detalhe()))
    }

    private fun validarIds(
        ids: List<String>,
        nomes: List<String>,
        arquivo: String,
    ) {
        exigir(ids.isNotEmpty(), arquivo) { "catálogo vazio" }
        ids.forEach { id -> exigir(ID_KEBAB.matches(id), arquivo) { "id fora do kebab-case: '$id'" } }
        exigir(
            ids.toSet().size == ids.size,
            arquivo,
        ) { "id repetido: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}" }
        exigir(nomes.none { it.isBlank() }, arquivo) { "nome vazio" }
    }

    private fun converterSotaques(lidos: List<SotaqueJson>): List<Sotaque> {
        validarIds(lidos.map { it.id }, lidos.map { it.nome }, SOTAQUES)
        return lidos.map { s ->
            val voz =
                VozDoSotaque(
                    ajuste(s.voz.tom, "${s.id}.voz.tom"),
                    ajuste(s.voz.velocidade, "${s.id}.voz.velocidade"),
                    s.voz.locale,
                )
            exigir(voz.locale == null || LOCALE.matches(voz.locale), SOTAQUES) {
                "${s.id}.voz.locale fora do formato it-IT: '${voz.locale}'"
            }
            Sotaque(s.id, s.nome, s.marca, s.vocabulario, voz, s.ativo)
        }
    }

    private fun ajuste(
        codigo: String,
        campo: String,
    ): Ajuste =
        Ajuste.entries.firstOrNull { it.codigo == codigo }
            ?: throw FalhaDeCatalogo(
                ErroCatalogo.Invalido(
                    SOTAQUES,
                    "$campo: use ${Ajuste.entries.joinToString { it.codigo }}, não '$codigo'",
                ),
            )

    private fun converterTemperamentos(lidos: List<TemperamentoJson>): List<Temperamento> {
        validarIds(lidos.map { it.id }, lidos.map { it.nome }, TEMPERAMENTOS)
        return lidos.map { t ->
            val e = t.expressaoBase
            listOf(
                Triple("sobrancelha", e.sobrancelha, ExpressaoBase.SOBRANCELHAS),
                Triple("boca", e.boca, ExpressaoBase.BOCAS),
                Triple("pose", e.pose, ExpressaoBase.POSES),
                Triple("olhar", e.olhar, ExpressaoBase.OLHARES),
            ).forEach { (parte, valor, aceitos) ->
                exigir(
                    valor in aceitos,
                    TEMPERAMENTOS,
                ) { "${t.id}.expressao_base.$parte: use ${aceitos.joinToString()}, não '$valor'" }
            }
            Temperamento(
                t.id,
                t.nome,
                t.comportamento,
                ExpressaoBase(e.sobrancelha, e.boca, e.pose, e.olhar, e.palpebra, e.suor),
                t.estiloDeFala,
                t.ativo,
            )
        }
    }

    private fun converterElenco(
        lidos: List<PersonagemJson>,
        sotaques: List<Sotaque>,
        temperamentos: List<Temperamento>,
    ): List<Personagem> {
        val ids =
            lidos.map { p ->
                IdPersonagem.doCodigo(p.id)
                    ?: falhar(ErroCatalogo.Invalido(ELENCO, "id de personagem desconhecido: '${p.id}'"))
            }
        exigir(ids.toSet().size == ids.size, ELENCO) {
            "personagem repetido: ${ids.groupBy { it }.filter { it.value.size > 1 }.keys}"
        }
        val faltando = IdPersonagem.TODOS - ids.toSet()
        exigir(faltando.isEmpty(), ELENCO) { "faltam personagens: $faltando" }
        // O nome pode repetir: desde o playtest do passo 57, as peças se chamam pelo tipo ("Torre")
        exigir(lidos.none { it.nome.isBlank() }, ELENCO) { "todo personagem precisa de um nome" }
        val sotaquesAtivos = sotaques.filter { it.ativo }.map { it.id }.toSet()
        val temperamentosAtivos = temperamentos.filter { it.ativo }.map { it.id }.toSet()
        val personagens =
            lidos.zip(ids) { p, id ->
                if (p.sotaqueId !in
                    sotaquesAtivos
                ) {
                    falhar(ErroCatalogo.ReferenciaInexistente(p.id, "sotaque_id", p.sotaqueId))
                }
                if (p.temperamentoId !in temperamentosAtivos) {
                    falhar(ErroCatalogo.ReferenciaInexistente(p.id, "temperamento_id", p.temperamentoId))
                }
                Personagem(id, p.nome, p.sotaqueId, p.temperamentoId)
            }
        // A ordem do elenco segue a do doc 05 §1, qualquer que seja a do arquivo
        return personagens.sortedBy { IdPersonagem.TODOS.indexOf(it.id) }
    }
}

@Serializable
private data class SotaquesJson(
    @SerialName("_sobre") val sobre: String = "",
    val idioma: String,
    val sotaques: List<SotaqueJson>,
)

@Serializable
private data class SotaqueJson(
    val id: String,
    val nome: String,
    val marca: String,
    val vocabulario: List<String> = emptyList(),
    val voz: VozJson = VozJson(),
    val ativo: Boolean = true,
)

@Serializable
private data class VozJson(
    val tom: String = "padrao",
    val velocidade: String = "padrao",
    val locale: String? = null,
)

@Serializable
private data class TemperamentosJson(
    @SerialName("_sobre") val sobre: String = "",
    val idioma: String,
    val temperamentos: List<TemperamentoJson>,
)

@Serializable
private data class TemperamentoJson(
    val id: String,
    val nome: String,
    val comportamento: String,
    @SerialName("expressao_base") val expressaoBase: ExpressaoJson,
    @SerialName("estilo_de_fala") val estiloDeFala: List<String> = emptyList(),
    val ativo: Boolean = true,
)

@Serializable
private data class ExpressaoJson(
    val sobrancelha: String = "nenhuma",
    val boca: String = "sorriso",
    val pose: String = "baixo",
    val olhar: String = "centro",
    val palpebra: Boolean = false,
    val suor: Boolean = false,
)

@Serializable
private data class ElencoJson(
    @SerialName("_sobre") val sobre: String = "",
    val idioma: String,
    val personagens: List<PersonagemJson>,
)

@Serializable
private data class PersonagemJson(
    val id: String,
    val nome: String,
    @SerialName("sotaque_id") val sotaqueId: String,
    @SerialName("temperamento_id") val temperamentoId: String,
)

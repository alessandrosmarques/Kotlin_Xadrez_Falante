package io.github.alessandrosmarques.xadrezbruxo.dialogo.banco

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Mínimo de frases por situação em cada sotaque, para o sorteio não repetir (doc 06 §1). */
const val MINIMO_POR_SITUACAO = 3

/**
 * Tamanho máximo do texto, para caber num balão de duas linhas (plano v1, passo 47). Cada variável
 * conta como [TAMANHO_DE_UMA_VARIAVEL] caracteres, o tamanho de um nome ou de uma casa por extenso.
 */
const val MAXIMO_DE_CARACTERES = 80

/** Quanto uma variável ocupa no balão, na conta do [MAXIMO_DE_CARACTERES]. */
const val TAMANHO_DE_UMA_VARIAVEL = 12

/** Formato do id: `<sotaque>.<situacao>.<nnn>`, com três dígitos. */
private val FORMATO_DO_ID = Regex("""([a-z_-]+)\.([a-z_]+)\.(\d{3})""")

/** Caminho de um arquivo dentro de `falas/`: `<idioma>/<sotaque>.json`. */
private val FORMATO_DO_CAMINHO = Regex("""([A-Za-z-]+)/([a-z_-]+)\.json""")

@Serializable
private data class ArquivoJson(
    @SerialName("_sobre") val sobre: String? = null,
    val sotaque: String,
    val idioma: String,
    val versao: Int,
    val falas: List<FalaJson>,
)

@Serializable
private data class FalaJson(
    val id: String,
    val situacao: String,
    val texto: String,
    val textoAudio: String? = null,
    val temperamentos: List<String> = emptyList(),
)

/**
 * Lê e valida o banco de falas (passo 46, doc 06, ADR-007). Cada problema vira uma linha que diz o
 * arquivo, a fala e o que corrigir; o teste do banco junta todas e quebra o CI com elas.
 *
 * Regras:
 * - o JSON segue o esquema (campo a mais ou a menos é erro, para pegar erro de digitação);
 * - o arquivo `<idioma>/<sotaque>.json` bate com o `idioma` e o `sotaque` de dentro, e o sotaque
 *   existe no catálogo;
 * - o id tem o formato `<sotaque>.<situacao>.<nnn>`, coerente com o arquivo e com a situação, e é
 *   único no banco inteiro;
 * - a situação é conhecida, e cada uma das 13 tem pelo menos [MINIMO_POR_SITUACAO] frases;
 * - o texto só usa variáveis conhecidas, cabe no balão e não se repete no sotaque;
 * - com variável no texto, o `textoAudio` é obrigatório e não tem variável;
 * - os temperamentos existem no catálogo.
 *
 * @param sotaques os ids dos sotaques ativos do catálogo.
 * @param temperamentos os ids dos temperamentos ativos do catálogo.
 */
class LeitorDeFalas(
    private val sotaques: Set<String>,
    private val temperamentos: Set<String>,
) {
    private val json = Json { ignoreUnknownKeys = false }

    /**
     * Lê os [arquivos] (caminho dentro de `falas/` → conteúdo). Devolve as falas de cada sotaque,
     * ou todos os problemas encontrados, em ordem.
     */
    fun ler(arquivos: Map<String, String>): Resultado<List<FalasDoSotaque>, List<String>> {
        val erros = mutableListOf<String>()
        // Os ids de todas as falas lidas, mesmo as com erro: o id repetido aparece junto com os outros erros
        val ids = mutableListOf<String>()
        val lidos = arquivos.toSortedMap().mapNotNull { (caminho, texto) -> lerArquivo(caminho, texto, erros, ids) }
        ids
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .keys
            .forEach { erros += "id '$it' repetido no banco: cada fala tem um id só seu" }
        return if (erros.isEmpty()) Resultado.Sucesso(lidos) else Resultado.Falha(erros)
    }

    private fun lerArquivo(
        caminho: String,
        texto: String,
        erros: MutableList<String>,
        ids: MutableList<String>,
    ): FalasDoSotaque? {
        val arquivo =
            try {
                json.decodeFromString<ArquivoJson>(texto)
            } catch (invalido: SerializationException) {
                erros += "$caminho: JSON fora do esquema: ${invalido.message?.lineSequence()?.first()}"
                return null
            } catch (invalido: IllegalArgumentException) {
                erros += "$caminho: JSON fora do esquema: ${invalido.message?.lineSequence()?.first()}"
                return null
            }
        ids += arquivo.falas.map { it.id }
        val antes = erros.size
        conferirCabecalho(caminho, arquivo, erros)
        val falas = arquivo.falas.mapNotNull { conferirFala(caminho, arquivo.sotaque, it, erros) }
        conferirCobertura(caminho, falas, erros)
        falas
            .groupBy { it.texto }
            .filterValues { it.size > 1 }
            .forEach { (repetido, iguais) ->
                erros += "$caminho: texto repetido em ${iguais.joinToString { it.id }}: \"$repetido\""
            }
        return if (erros.size == antes) FalasDoSotaque(arquivo.sotaque, arquivo.idioma, arquivo.versao, falas) else null
    }

    private fun conferirCabecalho(
        caminho: String,
        arquivo: ArquivoJson,
        erros: MutableList<String>,
    ) {
        val partes = FORMATO_DO_CAMINHO.matchEntire(caminho)
        if (partes == null) {
            erros += "$caminho: o arquivo deve ficar em falas/<idioma>/<sotaque>.json"
            return
        }
        val (idioma, sotaque) = partes.destructured
        if (arquivo.idioma != idioma) erros += "$caminho: idioma '${arquivo.idioma}' diferente da pasta '$idioma'"
        if (arquivo.sotaque != sotaque) erros += "$caminho: sotaque '${arquivo.sotaque}' diferente do nome do arquivo"
        if (arquivo.sotaque !in sotaques) {
            erros += "$caminho: sotaque '${arquivo.sotaque}' não existe no catálogo sotaques.json (ou está inativo)"
        }
        if (arquivo.versao < 1) erros += "$caminho: versao deve ser 1 ou mais"
    }

    private fun conferirFala(
        caminho: String,
        sotaque: String,
        fala: FalaJson,
        erros: MutableList<String>,
    ): Fala? {
        val onde = "$caminho, ${fala.id}"
        val antes = erros.size
        val situacao = SituacaoDaFala.doCodigo(fala.situacao)
        if (situacao == null) {
            erros += "$onde: situação '${fala.situacao}' desconhecida; as conhecidas são " +
                SituacaoDaFala.entries.joinToString { it.codigo }
        }
        conferirId(onde, fala, sotaque, erros)
        conferirTexto(onde, fala, erros)
        fala.temperamentos.filter { it !in temperamentos }.forEach {
            erros += "$onde: temperamento '$it' não existe no catálogo temperamentos.json (ou está inativo)"
        }
        if (erros.size > antes || situacao == null) return null
        return Fala(fala.id, situacao, fala.texto, fala.textoAudio, fala.temperamentos.toSet())
    }

    private fun conferirId(
        onde: String,
        fala: FalaJson,
        sotaque: String,
        erros: MutableList<String>,
    ) {
        val partes = FORMATO_DO_ID.matchEntire(fala.id)
        when {
            partes == null -> {
                erros += "$onde: id fora do formato <sotaque>.<situacao>.<nnn> (ex.: $sotaque.dica.001)"
            }

            partes.groupValues[1] != sotaque -> {
                erros +=
                    "$onde: o id começa com '${partes.groupValues[1]}', mas o arquivo é do sotaque '$sotaque'"
            }

            partes.groupValues[2] != fala.situacao -> {
                erros +=
                    "$onde: o id diz '${partes.groupValues[2]}', mas a situação é '${fala.situacao}'"
            }
        }
    }

    private fun conferirTexto(
        onde: String,
        fala: FalaJson,
        erros: MutableList<String>,
    ) {
        if (fala.texto.isBlank()) erros += "$onde: texto vazio"
        val variaveis = VariaveisDaFala.doTexto(fala.texto)
        variaveis.filter { it !in VariaveisDaFala.PERMITIDAS }.forEach {
            erros += "$onde: variável {$it} desconhecida; as permitidas são " +
                VariaveisDaFala.PERMITIDAS.joinToString { v -> "{$v}" }
        }
        if (fala.texto.count { it == '{' } != fala.texto.count { it == '}' }) erros += "$onde: chave sem par no texto"
        val tamanho = VariaveisDaFala.semVariaveis(fala.texto).length + variaveis.size * TAMANHO_DE_UMA_VARIAVEL
        if (tamanho > MAXIMO_DE_CARACTERES) {
            erros += "$onde: texto longo demais para o balão ($tamanho de $MAXIMO_DE_CARACTERES caracteres)"
        }
        val audio = fala.textoAudio
        when {
            variaveis.isNotEmpty() && audio.isNullOrBlank() -> {
                erros +=
                    "$onde: texto com variável precisa de textoAudio, a versão sem variável que se grava"
            }

            audio != null && VariaveisDaFala.doTexto(audio).isNotEmpty() -> {
                erros +=
                    "$onde: textoAudio não pode ter variável"
            }
        }
    }

    private fun conferirCobertura(
        caminho: String,
        falas: List<Fala>,
        erros: MutableList<String>,
    ) {
        val porSituacao = falas.groupingBy { it.situacao }.eachCount()
        SituacaoDaFala.entries.forEach { situacao ->
            val quantas = porSituacao[situacao] ?: 0
            if (quantas < MINIMO_POR_SITUACAO) {
                erros +=
                    "$caminho: a situação '${situacao.codigo}' tem $quantas frase(s); o mínimo é $MINIMO_POR_SITUACAO"
            }
        }
    }
}

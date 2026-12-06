import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.Locale

/** Marca de ordem de bytes do UTF-8: sem ela, o Excel abre o CSV com os acentos trocados. */
private const val BOM = "﻿"

/** Separador do Excel em português: a vírgula é o separador decimal. */
private const val SEPARADOR = ";"

/** Fim de linha do Windows, o que o Excel espera. */
private const val FIM_DE_LINHA = "\r\n"

private const val CEM = 100.0

/** Uma fala lida do banco, só com o que o roteiro precisa. */
private data class FalaDoRoteiro(
    val id: String,
    val sotaque: String,
    val idioma: String,
    val situacao: String,
    val texto: String,
    val textoAudio: String?,
) {
    /** O que se grava: a versão sem variável, se houver; senão, o próprio texto. */
    val aGravar: String
        get() = textoAudio ?: texto

    /** O arquivo de áudio esperado, pela convenção do ADR-007: um por peça que diz a fala. */
    val arquivo: String
        get() = "audio/$idioma/<peça>/$id.ogg"

    /** A chave para achar os áudios gravados desta fala, em qualquer peça. */
    val chave: String
        get() = "$idioma/$id"
}

/** `audio/<idioma>/<peça>/<id>.ogg` (ADR-007, áudio por peça desde 02/12/2026). */
private val AUDIO_POR_PECA = Regex("audio/([^/]+)/([^/]+)/([^/]+)\\.ogg")

/**
 * Gera o roteiro de gravação das falas e o relatório de cobertura de áudio (passo 51, doc 06 §1):
 * - `falas-roteiro.csv`, em UTF-8 com BOM e `;`, que o Excel abre com a acentuação certa: id,
 *   sotaque, situação, texto, textoAudio, o que gravar e o arquivo esperado;
 * - `cobertura-audio.md`: quantas falas têm áudio, por sotaque, a lista de todas as falas e os
 *   áudios que não pertencem a nenhuma fala.
 */
abstract class GerarRoteiroDeAudioTask : DefaultTask() {
    /** A pasta `falas` dos assets, com `<idioma>/<sotaque>.json`. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val falas: DirectoryProperty

    /** Os arquivos da pasta `audio` dos assets (pode não existir: nenhuma fala tem áudio). */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val audios: ConfigurableFileCollection

    /** A raiz dos assets, para o caminho relativo de cada áudio. */
    @get:org.gradle.api.tasks.Internal
    abstract val assets: DirectoryProperty

    /** O CSV do roteiro. */
    @get:OutputFile
    abstract val roteiro: RegularFileProperty

    /** O relatório de cobertura em Markdown. */
    @get:OutputFile
    abstract val cobertura: RegularFileProperty

    /** Lê o banco e escreve os dois arquivos. */
    @TaskAction
    fun gerar() {
        val todas = lerFalas(falas.get().asFile)
        val raiz = assets.get().asFile
        val existentes = audios.files.filter { it.isFile }.map { it.relativeTo(raiz).invariantSeparatorsPath }.toSet()
        val pecas = pecasPorFala(existentes)
        escrever(roteiro.get().asFile, csv(todas))
        escrever(cobertura.get().asFile, relatorio(todas, existentes, pecas))
        logger.lifecycle(
            "Roteiro com ${todas.size} falas em ${roteiro.get().asFile}; " +
                "${todas.count { it.chave in pecas }} com áudio (${cobertura.get().asFile.name})",
        )
    }

    private fun lerFalas(pasta: File): List<FalaDoRoteiro> =
        pasta
            .walkTopDown()
            .filter { it.isFile && it.extension == "json" }
            .sortedBy { it.relativeTo(pasta).invariantSeparatorsPath }
            .flatMap { arquivo ->
                @Suppress("UNCHECKED_CAST") // O formato é validado pelo BancoDeFalasTest (passo 46)
                val json = JsonSlurper().parse(arquivo, "UTF-8") as Map<String, Any?>
                val sotaque = json["sotaque"] as String
                val idioma = json["idioma"] as String
                @Suppress("UNCHECKED_CAST")
                (json["falas"] as List<Map<String, Any?>>).map { fala ->
                    FalaDoRoteiro(
                        id = fala["id"] as String,
                        sotaque = sotaque,
                        idioma = idioma,
                        situacao = fala["situacao"] as String,
                        texto = fala["texto"] as String,
                        textoAudio = fala["textoAudio"] as String?,
                    )
                }
            }.toList()

    private fun csv(falas: List<FalaDoRoteiro>): String =
        buildString {
            append(BOM)
            append(linha("id", "sotaque", "situação", "texto", "textoAudio", "a gravar", "arquivo"))
            falas.forEach { append(linha(it.id, it.sotaque, it.situacao, it.texto, it.textoAudio.orEmpty(), it.aGravar, it.arquivo)) }
        }

    /** Uma linha com todos os campos entre aspas (as falas têm vírgula, ponto e vírgula e aspas). */
    private fun linha(vararg campos: String): String =
        campos.joinToString(SEPARADOR) { "\"" + it.replace("\"", "\"\"") + "\"" } + FIM_DE_LINHA

    /** Para cada fala com áudio (`<idioma>/<id>`), as peças que a dizem com voz. */
    private fun pecasPorFala(existentes: Set<String>): Map<String, List<String>> =
        existentes
            .mapNotNull { AUDIO_POR_PECA.matchEntire(it)?.destructured }
            .groupBy({ (idioma, _, id) -> "$idioma/$id" }, { (_, peca, _) -> peca })
            .mapValues { (_, lista) -> lista.sorted() }

    private fun relatorio(
        falas: List<FalaDoRoteiro>,
        existentes: Set<String>,
        pecas: Map<String, List<String>>,
    ): String =
        buildString {
            val comAudio = falas.count { it.chave in pecas }
            appendLine("# Cobertura de áudio das falas")
            appendLine()
            appendLine("Gerado por `gerarRoteiroDeAudio` (passo 51). ${falas.size} falas, $comAudio com áudio (${pct(comAudio, falas.size)}).")
            appendLine()
            appendLine("| Sotaque | Falas | Com áudio | Cobertura |")
            appendLine("|---|---|---|---|")
            falas.groupBy { it.sotaque }.forEach { (sotaque, doSotaque) ->
                val com = doSotaque.count { it.chave in pecas }
                appendLine("| $sotaque | ${doSotaque.size} | $com | ${pct(com, doSotaque.size)} |")
            }
            appendLine()
            val chaves = falas.map { it.chave }.toSet()
            val orfaos =
                existentes.filterNot { caminho ->
                    AUDIO_POR_PECA.matchEntire(caminho)?.destructured?.let { (idioma, _, id) -> "$idioma/$id" in chaves } == true
                }
            appendLine("## Áudios sem fala")
            appendLine()
            if (orfaos.isEmpty()) appendLine("Nenhum.") else orfaos.sorted().forEach { appendLine("- `$it`") }
            appendLine()
            appendLine("## Todas as falas")
            appendLine()
            appendLine("| Id | Peças com áudio | A gravar |")
            appendLine("|---|---|---|")
            falas.forEach {
                val com = pecas[it.chave]?.joinToString(", ") ?: "—"
                appendLine("| `${it.id}` | $com | ${it.aGravar.replace("|", "\\|")} |")
            }
        }

    private fun pct(
        parte: Int,
        total: Int,
    ): String = if (total == 0) "0 %" else String.format(Locale.ROOT, "%.0f %%", CEM * parte / total)

    private fun escrever(
        arquivo: File,
        texto: String,
    ) {
        arquivo.parentFile.mkdirs()
        arquivo.writeText(texto, Charsets.UTF_8)
    }
}

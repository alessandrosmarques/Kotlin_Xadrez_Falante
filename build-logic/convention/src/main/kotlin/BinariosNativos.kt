import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.security.MessageDigest

/** Tamanho do bloco de leitura no cálculo do SHA-256. */
private const val BLOCO = 64 * 1024

/**
 * Confere os binários nativos versionados (o Stockfish em `jniLibs`, passo 30) contra o arquivo de
 * somas gerado pelo `third_party/stockfish/build.ps1 -Instalar`. Assim um `.so` trocado à mão, ou
 * corrompido no Git, quebra o build em vez de entrar no APK sem ninguém ver.
 */
abstract class VerificarBinariosNativosTask : DefaultTask() {
    /** Arquivo no formato do `sha256sum`: `<hash>  <abi>/<arquivo>.so` por linha. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val somas: RegularFileProperty

    /** Pasta `jniLibs` com uma subpasta por ABI. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val pasta: DirectoryProperty

    /** Lista todas as divergências de uma vez. */
    @TaskAction
    fun verificar() {
        val raiz = pasta.get().asFile
        val esperadas =
            somas.get().asFile.readLines()
                .filter { it.isNotBlank() }
                .associate { linha -> linha.substringAfter("  ").trim() to linha.substringBefore("  ").trim() }
        val presentes =
            raiz.walkTopDown().filter { it.isFile && it.extension == "so" }
                .map { it.relativeTo(raiz).invariantSeparatorsPath }
                .toSet()

        val erros = mutableListOf<String>()
        for ((caminho, hash) in esperadas) {
            val arquivo = File(raiz, caminho)
            when {
                !arquivo.isFile -> erros += "falta $caminho"
                sha256(arquivo) != hash.lowercase() -> erros += "SHA-256 diferente em $caminho"
            }
        }
        (presentes - esperadas.keys).forEach { erros += "$it não está no arquivo de somas" }

        if (erros.isNotEmpty()) {
            throw GradleException(
                "Binários nativos diferentes do esperado (rode third_party/stockfish/build.ps1 -Instalar):\n" +
                    erros.joinToString("\n") { "  - $it" },
            )
        }
    }

    private fun sha256(arquivo: File): String {
        val resumo = MessageDigest.getInstance("SHA-256")
        arquivo.inputStream().use { entrada ->
            val bloco = ByteArray(BLOCO)
            while (true) {
                val lidos = entrada.read(bloco)
                if (lidos < 0) break
                resumo.update(bloco, 0, lidos)
            }
        }
        return resumo.digest().joinToString("") { "%02x".format(it) }
    }
}

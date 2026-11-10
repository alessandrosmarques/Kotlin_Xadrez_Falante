import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure

/**
 * Biblioteca Kotlin/JVM pura (`:core:regras`, `:core:personalidade`, `:core:dominio`).
 *
 * Sem Android de propósito: os testes rodam na JVM em segundos e o domínio fica reaproveitável
 * (CLAUDE.md, regra 2).
 */
class ConvencaoJvmLibrary : Plugin<Project> {
    override fun apply(alvo: Project) {
        with(alvo) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")

            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = VERSAO_JAVA
                targetCompatibility = VERSAO_JAVA
            }
            configurarKotlin()
            configurarQualidade()
            // Cobertura de testes (doc 09). A meta mínima fica no build de cada módulo que a exige.
            pluginManager.apply("org.jetbrains.kotlinx.kover")

            configurarTestes()
        }
    }
}

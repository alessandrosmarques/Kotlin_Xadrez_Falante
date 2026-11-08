import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import io.gitlab.arturbosch.detekt.getSupportedKotlinVersion
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** Versão de Java/bytecode de todo o projeto: o AGP exige 17+ e o JBR 21 compila para 17 sem problema. */
internal val VERSAO_JAVA = JavaVersion.VERSION_17

/** Catálogo `gradle/libs.versions.toml`, acessível dentro dos plugins de convenção. */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/** Lê uma versão do catálogo como número (ex.: `sdkCompilacao`). */
internal fun VersionCatalog.versaoInt(nome: String): Int = findVersion(nome).get().requiredVersion.toInt()

/** Lê uma versão do catálogo como texto. */
internal fun VersionCatalog.versao(nome: String): String = findVersion(nome).get().requiredVersion

/** Biblioteca do catálogo pelo alias (ex.: `junit-jupiter`). */
internal fun VersionCatalog.biblioteca(alias: String) = findLibrary(alias).get()

/** Bytecode Java 17 em todas as compilações Kotlin do módulo. */
internal fun Project.configurarKotlin() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            // Avisos viram erro: o guia (doc 15 §12) não admite aviso ignorado
            allWarningsAsErrors.set(true)
        }
    }
}

/**
 * Aplica ktlint e detekt com as regras do passo 2 (`.editorconfig` e `config/detekt/detekt.yml`)
 * e a verificação das regras de dependência entre módulos do passo 7 ([configurarArquitetura]).
 * Todo módulo passa por aqui, para que a qualidade seja a mesma em todo o projeto.
 */
internal fun Project.configurarQualidade() {
    configurarArquitetura()
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")
    pluginManager.apply("io.gitlab.arturbosch.detekt")

    extensions.configure<KtlintExtension> {
        version.set(libs.versao("ktlint"))
    }
    extensions.configure<DetektExtension> {
        config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))
        buildUponDefaultConfig = true
        parallel = true
    }
    // Sem alvo explícito, o detekt usa a versão do JDK que roda o Gradle; com o JDK 25 do
    // Android Studio ele recusa ("Invalid value (25) passed to --jvm-target").
    tasks.withType<Detekt>().configureEach {
        jvmTarget = VERSAO_JAVA.toString()
    }
    // O detekt roda com o compilador Kotlin com que foi publicado. Sem isto, o Gradle tenta
    // usar o Kotlin do projeto (mais novo) e o detekt falha ao iniciar.
    configurations.matching { it.name == "detekt" }.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin") {
                useVersion(getSupportedKotlinVersion())
            }
        }
    }
}

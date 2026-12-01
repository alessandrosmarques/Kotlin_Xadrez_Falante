import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Injeção de dependências com Hilt; o código gerado sai do KSP (mais rápido que o kapt). */
class ConvencaoAndroidHilt : Plugin<Project> {
    override fun apply(alvo: Project) {
        with(alvo) {
            pluginManager.apply("com.google.devtools.ksp")
            pluginManager.apply("com.google.dagger.hilt.android")

            dependencies {
                add("implementation", libs.biblioteca("hilt-android"))
                add("ksp", libs.biblioteca("hilt-compiler"))
            }

            // O KSP sempre roda de novo, sem reaproveitar o cache de build. No CI, uma saída do
            // KSP restaurada do cache veio sem os .java gerados (o javac do módulo ficou
            // NO-SOURCE), e o Hilt do app perdeu os módulos dele: MissingBinding nos PRs #64
            // (:core:motor) e #66 (:core:dados), sem mudança de código. Custa poucos segundos.
            tasks.matching { it.name.startsWith("ksp") && it.name.endsWith("Kotlin") }.configureEach {
                outputs.doNotCacheIf("saída do KSP restaurada do cache veio incompleta no CI") { true }
            }
        }
    }
}

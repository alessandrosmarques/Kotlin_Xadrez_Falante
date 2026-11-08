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
        }
    }
}

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Liga o Compose num módulo Android (aplicativo ou biblioteca). Aplique depois de
 * `xadrezbruxo.android.application` ou `xadrezbruxo.android.library`.
 *
 * As versões das bibliotecas do Compose vêm do BOM, para que todas sejam compatíveis entre si.
 */
class ConvencaoAndroidCompose : Plugin<Project> {
    override fun apply(alvo: Project) {
        with(alvo) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            // A prévia do Compose e os testes de captura de tela (passo 19) precisam dos recursos
            // Android compilados também nos testes unitários.
            extensions.findByType(ApplicationExtension::class.java)?.apply {
                buildFeatures.compose = true
                testOptions.unitTests.isIncludeAndroidResources = true
            }
            extensions.findByType(LibraryExtension::class.java)?.apply {
                buildFeatures.compose = true
                testOptions.unitTests.isIncludeAndroidResources = true
            }

            dependencies {
                val bom = platform(libs.biblioteca("androidx-compose-bom"))
                add("implementation", bom)
                add("implementation", libs.biblioteca("androidx-compose-ui"))
                add("implementation", libs.biblioteca("androidx-compose-material3"))
                add("implementation", libs.biblioteca("androidx-compose-ui-tooling-preview"))
                add("debugImplementation", libs.biblioteca("androidx-compose-ui-tooling"))
                add("androidTestImplementation", bom)
            }
            configurarTestesCompose()
        }
    }
}

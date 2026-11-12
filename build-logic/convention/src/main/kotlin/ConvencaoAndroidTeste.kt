import com.android.build.api.dsl.TestExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Módulo de teste Android à parte (`:benchmark`, `:e2e`): instala junto com o app e o controla
 * de fora, no aparelho.
 * Mesmos SDKs, bytecode e qualidade dos outros módulos.
 */
class ConvencaoAndroidTeste : Plugin<Project> {
    override fun apply(alvo: Project) {
        with(alvo) {
            pluginManager.apply("com.android.test")

            extensions.configure<TestExtension> {
                compileSdk {
                    version = release(libs.versaoInt("sdkCompilacao")) {
                        minorApiLevel = libs.versaoInt("sdkCompilacaoMenor")
                    }
                }
                defaultConfig {
                    minSdk = libs.versaoInt("sdkMinimo")
                    targetSdk = libs.versaoInt("sdkAlvo")
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                compileOptions {
                    sourceCompatibility = VERSAO_JAVA
                    targetCompatibility = VERSAO_JAVA
                }
            }
            configurarKotlin()
            configurarQualidade()
        }
    }
}

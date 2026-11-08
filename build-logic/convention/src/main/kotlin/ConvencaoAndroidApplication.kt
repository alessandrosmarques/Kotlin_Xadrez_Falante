import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Módulo `:app`. SDKs do catálogo (`sdkMinimo` 26 = Android 8.0, RNF-01).
 *
 * O AGP 9 já compila Kotlin nos módulos Android, por isso o plugin `kotlin-android` não é aplicado.
 */
class ConvencaoAndroidApplication : Plugin<Project> {
    override fun apply(alvo: Project) {
        with(alvo) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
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
            configurarTestesAndroid()
        }
    }
}

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Biblioteca Android (`:feature:*`, `:core:ui`, `:core:motor`, `:core:dialogo`, `:core:dados`). */
class ConvencaoAndroidLibrary : Plugin<Project> {
    override fun apply(alvo: Project) {
        with(alvo) {
            pluginManager.apply("com.android.library")

            extensions.configure<LibraryExtension> {
                compileSdk {
                    version = release(libs.versaoInt("sdkCompilacao")) {
                        minorApiLevel = libs.versaoInt("sdkCompilacaoMenor")
                    }
                }
                defaultConfig {
                    minSdk = libs.versaoInt("sdkMinimo")
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                compileOptions {
                    sourceCompatibility = VERSAO_JAVA
                    targetCompatibility = VERSAO_JAVA
                }
                // Biblioteca não tem targetSdk; sem isto o Robolectric usaria o compileSdk (37),
                // que ele ainda não simula
                testOptions.targetSdk = libs.versaoInt("sdkAlvo")
            }
            configurarKotlin()
            configurarQualidade()
            configurarTestesAndroid()
        }
    }
}

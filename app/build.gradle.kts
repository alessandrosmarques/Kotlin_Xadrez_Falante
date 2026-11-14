// Aplicativo: Activity única, navegação e injeção de dependências (passo 5).
plugins {
    alias(libs.plugins.xadrezbruxo.android.application)
    alias(libs.plugins.xadrezbruxo.android.compose)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    // Rotas de navegação tipadas são objetos @Serializable
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo"
    defaultConfig {
        // Provisório até a publicação (Q6): depois de publicado na Play não pode mudar
        applicationId = "io.github.alessandrosmarques.xadrezbruxo"
        versionCode = 1
        versionName = "0.1.0"
    }
    // O Stockfish (libstockfish.so, de :core:motor) é um executável: o Android precisa extraí-lo
    // para o nativeLibraryDir na instalação, o único lugar de onde o app pode executá-lo (passo 30)
    packaging.jniLibs.useLegacyPackaging = true
    buildTypes {
        // Para o Macrobenchmark (passo 22): igual ao release, mas assinado com a chave de debug
        // e "profileable" (manifesto em src/benchmark), sem mexer no release de verdade
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    implementation(project(":feature:menu"))
    implementation(project(":feature:partida"))
    implementation(project(":feature:exercito"))
    implementation(project(":core:ui"))
    implementation(project(":core:dominio"))
    // Implementações das interfaces do domínio, ligadas pela injeção de dependências
    implementation(project(":core:motor"))
    implementation(project(":core:dialogo"))
    implementation(project(":core:dados"))
}

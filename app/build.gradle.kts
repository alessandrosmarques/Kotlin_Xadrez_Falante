// Aplicativo: Activity única, navegação e injeção de dependências (passo 5).
plugins {
    alias(libs.plugins.xadrezbruxo.android.application)
    alias(libs.plugins.xadrezbruxo.android.compose)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    // Rotas de navegação tipadas são objetos @Serializable
    alias(libs.plugins.kotlin.serialization)
    // Passo 58: recebe o Baseline Profile gerado pelo :benchmark e cria o tipo benchmarkRelease
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo"
    defaultConfig {
        // Definitivo (Q6, escolhido pelo responsável em 08/12/2026): depois de publicado na Play não pode mudar.
        // Independe do namespace, que segue io.github.alessandrosmarques.xadrezbruxo nos pacotes do código
        applicationId = "br.app.asmsg.xadrez"
        versionCode = 1
        versionName = "0.1.0"
    }
    // O Stockfish (libstockfish.so, de :core:motor) é um executável: o Android precisa extraí-lo
    // para o nativeLibraryDir na instalação, o único lugar de onde o app pode executá-lo (passo 30)
    packaging.jniLibs.useLegacyPackaging = true
    // O balanceamento.json e os catálogos também entram como assets (passo 58): no Android, ler
    // recurso Java com getResource abre e varre o APK inteiro na primeira vez (~300 ms na thread
    // principal, visto com o StrictMode). O arquivo continua um só, no módulo de origem.
    sourceSets.getByName("main").assets.srcDir("../core/dominio/src/main/resources")
    sourceSets.getByName("main").assets.srcDir("../core/personalidade/src/main/resources")
    // Lidos só como assets no app: a cópia na raiz do APK, como recurso Java, ficaria sem uso
    packaging.resources.excludes += listOf("balanceamento.json", "catalogo/**")
    buildTypes {
        // R8 (passo 58): encolhe e otimiza o código e tira recursos sem uso. As bibliotecas trazem
        // as próprias regras (Hilt, Room, serialização); as do app ficam em proguard-rules.pro.
        // O Macrobenchmark mede o tipo benchmarkRelease, que o plugin do Baseline Profile cria a
        // partir deste, com R8, assinado com a chave de debug e "profileable"
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    // Instala o Baseline Profile na instalação do app: a abertura já começa com o código compilado
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":benchmark"))
    // Vazamentos de memória só no debug; não entra no app publicado
    debugImplementation(libs.leakcanary.android)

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

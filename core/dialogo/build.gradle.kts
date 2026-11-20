// Banco de falas, seleção e reprodutor de fala com áudio opcional (doc 06, ADR-007).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    // O seletor de falas injetado como a interface Falas do domínio (passo 48)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    // Leitura e validação do banco de falas em JSON (passo 46)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.dialogo"
    // Os áudios de exemplo do teste do reprodutor (passo 50) ficam só nos testes, nunca no APK
    testOptions.unitTests.isIncludeAndroidResources = true
    sourceSets.getByName("test").assets.srcDir("src/test/assets")
}

dependencies {
    implementation(project(":core:dominio"))
    implementation(libs.kotlinx.serialization.json)

    // O reprodutor com os assets e o MediaPlayer de verdade, na JVM (passo 50)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
}

// O teste do banco lê os JSON direto da pasta: mudar uma fala tem de rodar o teste de novo
tasks.withType<Test>().configureEach {
    inputs.files(fileTree("src/main/assets/falas")).withPropertyName("bancoDeFalas")
    // O Robolectric mexe em internos do JDK que o JDK 17+ fecha por padrão (ver ConvencaoAndroidCompose)
    jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED", "--add-opens=java.base/java.io=ALL-UNNAMED")
}

// Roteiro de gravação e cobertura de áudio das falas (passo 51, doc 06): em build/roteiro/
tasks.register<GerarRoteiroDeAudioTask>("gerarRoteiroDeAudio") {
    description = "Gera falas-roteiro.csv (Excel) e cobertura-audio.md a partir do banco de falas (passo 51)."
    group = "falas"
    val assetsPrincipais = layout.projectDirectory.dir("src/main/assets")
    falas.set(assetsPrincipais.dir("falas"))
    assets.set(assetsPrincipais)
    audios.from(fileTree(assetsPrincipais.dir("audio")))
    roteiro.set(layout.buildDirectory.file("roteiro/falas-roteiro.csv"))
    cobertura.set(layout.buildDirectory.file("roteiro/cobertura-audio.md"))
}

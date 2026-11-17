// Processo Stockfish, cliente UCI, níveis de ELO e análise (doc 07).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    // AdversarioIa e ClienteUci injetados no app (passo 33)
    alias(libs.plugins.xadrezbruxo.android.hilt)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.motor"
    // O Stockfish é um executável com nome de biblioteca (passo 30). Extraído no nativeLibraryDir,
    // ele pode ser executado; dentro do APK sem compressão, não. Vale para o APK de teste deste
    // módulo; o do app tem a mesma opção em app/build.gradle.kts
    packaging.jniLibs.useLegacyPackaging = true
}

dependencies {
    implementation(project(":core:dominio"))

    // Testes no aparelho: o binário de verdade, fora do CI (sem emulador lá)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.junit4)
}

// Os .so versionados precisam bater com o third_party/stockfish/SHA256SUMS antes de qualquer build
val verificarStockfish =
    tasks.register<VerificarBinariosNativosTask>("verificarStockfish") {
        description = "Confere o SHA-256 do Stockfish em src/main/jniLibs (passo 30)."
        somas.set(rootProject.layout.projectDirectory.file("third_party/stockfish/SHA256SUMS"))
        pasta.set(layout.projectDirectory.dir("src/main/jniLibs"))
    }
tasks.named("preBuild") { dependsOn(verificarStockfish) }

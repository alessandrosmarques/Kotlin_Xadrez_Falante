// Personagens, skins, renomear e reiniciar o exército.
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
    // ViewModel com os repositórios injetados (passo 54)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    // Captura de referência da ficha do personagem (passo 54)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.feature.exercito"
}

roborazzi {
    // Referências versionadas junto do código: a captura aprovada é a que fica no Git
    outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
}

dependencies {
    implementation(project(":core:dominio"))
    testImplementation(testFixtures(project(":core:dominio")))
    implementation(project(":core:ui"))
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}

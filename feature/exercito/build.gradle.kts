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
    // O pedido da permissão do microfone na tela da voz do jogador (ADR-012); a mesma do :app
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)

    // Checagens do Accessibility Scanner (ATF) nas telas, no emulador, fora do CI (passo 57):
    // .\gradlew.bat :feature:exercito:connectedDebugAndroidTest
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}

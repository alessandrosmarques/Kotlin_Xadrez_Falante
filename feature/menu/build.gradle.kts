// Menu inicial, nova partida, configurações e créditos.
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
    // ViewModel com o repositório injetado (passo 27)
    alias(libs.plugins.xadrezbruxo.android.hilt)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.feature.menu"
}

dependencies {
    implementation(project(":core:dominio"))
    testImplementation(testFixtures(project(":core:dominio")))
    implementation(project(":core:ui"))
    implementation(libs.androidx.hilt.navigation.compose)
    // FileProvider do compartilhamento do PGN (passo 28)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Checagens do Accessibility Scanner (ATF) nas telas, no emulador, fora do CI (passo 57):
    // .\gradlew.bat :feature:menu:connectedDebugAndroidTest
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}

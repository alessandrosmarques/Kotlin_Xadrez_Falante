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
    implementation(project(":core:ui"))
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}

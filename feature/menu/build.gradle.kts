// Menu inicial, nova partida, configurações e créditos.
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.feature.menu"
}

dependencies {
    implementation(project(":core:dominio"))
    implementation(project(":core:ui"))
}

// Testes de ponta a ponta (passo 27): controlam o app instalado de fora, como um jogador, com o
// UiAutomator. Ficam num processo separado do app para poderem matá-lo e abri-lo de novo.
// Rodam à mão, fora do CI, com o emulador ligado: .\gradlew.bat :e2e:connectedDebugAndroidTest
plugins {
    alias(libs.plugins.xadrezbruxo.android.test)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.e2e"
    targetProjectPath = ":app"

    // O teste roda no próprio processo, não no do app: matar o app não derruba o teste
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.test.uiautomator)
    // Regras do jogo para o teste saber os lances legais e ler a faixa de lances (passo 33)
    implementation(project(":core:regras"))
}

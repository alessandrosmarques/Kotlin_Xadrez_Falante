// Macrobenchmark e Baseline Profile (passos 22 e 58): mede o app no aparelho ou emulador e gera o
// perfil que o :app empacota. Roda à mão, fora do CI (comandos no doc 09).
plugins {
    alias(libs.plugins.xadrezbruxo.android.test)
    // Gera o Baseline Profile num tipo sem R8 (nonMinifiedRelease) e mede no benchmarkRelease
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.benchmark"
    targetProjectPath = ":app"

    defaultConfig {
        // No emulador os números servem para achar quedas de quadro, não como valor absoluto
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    // O teste se instrumenta sozinho e só controla o app de fora, como um jogador
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

baselineProfile {
    // Usa o aparelho ou emulador ligado, não um dispositivo gerenciado pelo Gradle
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.uiautomator)
}

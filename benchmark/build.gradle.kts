// Macrobenchmark (passo 22): mede os quadros das animações do tabuleiro no aparelho ou emulador.
// Roda à mão, fora do CI: .\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
plugins {
    alias(libs.plugins.xadrezbruxo.android.test)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.benchmark"
    targetProjectPath = ":app"

    defaultConfig {
        // No emulador os números servem para achar quedas de quadro, não como valor absoluto
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    buildTypes {
        // Mede o app no tipo "benchmark" (como o release, mas instalável com a chave de debug)
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    // O teste se instrumenta sozinho e só controla o app de fora, como um jogador
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.uiautomator)
}

// Só a variante "benchmark" faz sentido aqui
androidComponents {
    beforeVariants(selector().all()) { variante ->
        variante.enable = variante.buildType == "benchmark"
    }
}

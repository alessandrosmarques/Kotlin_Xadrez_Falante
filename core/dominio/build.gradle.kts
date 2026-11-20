// Casos de uso e interfaces de repositório. Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
    // Carregador tipado do balanceamento.json (doc 15 §10, passo 32)
    alias(libs.plugins.kotlin.serialization)
    // Dublês de teste (repositório em memória) que as features usam nos testes delas (passo 28)
    `java-test-fixtures`
}

dependencies {
    api(project(":core:regras"))
    api(project(":core:personalidade"))
    // Flow nas interfaces de repositório (o menu observa a partida em andamento, passo 27)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
}

// Simulação de balanceamento (passo 45): centenas de partidas simuladas com a personalidade ligada.
// Fora do `test` (leva minutos); o relatório sai em build/simulacao/relatorio-balanceamento.md.
val simularBalanceamento by tasks.registering(Test::class) {
    description = "Simula partidas com a personalidade e gera o relatório de balanceamento (passo 45)."
    group = "verification"
    val teste = sourceSets["test"]
    testClassesDirs = teste.output.classesDirs
    classpath = teste.runtimeClasspath
    useJUnitPlatform()
    filter { includeTestsMatching("*SimulacaoDeBalanceamentoTest.relatorio*") }
    systemProperty("simulacao", "true")
    listOf("simulacaoCarreiras", "simulacaoPartidas").forEach { nome ->
        providers.gradleProperty(nome).orNull?.let { systemProperty(nome, it) }
    }
    // O relatório é o resultado: roda sempre que pedido
    outputs.upToDateWhen { false }
    testLogging.showStandardStreams = true
}

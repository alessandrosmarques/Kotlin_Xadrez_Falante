// Regras FIDE: tabuleiro, lances, FEN, PGN, SAN e detector de táticas. Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
    alias(libs.plugins.kover)
}

// Microbenchmark (passo 18) fora do `test` comum: tempo depende da máquina e viraria teste
// instável no CI. Rode com `.\gradlew.bat :core:regras:desempenho`.
tasks.test {
    useJUnitPlatform { excludeTags("desempenho") }
}

tasks.register<Test>("desempenho") {
    description = "Mede o tempo das operações mais usadas das regras (passo 18)."
    group = "verification"
    useJUnitPlatform { includeTags("desempenho") }
    testClassesDirs =
        sourceSets.test
            .get()
            .output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    // Sempre mede de novo, mesmo sem mudança no código
    outputs.upToDateWhen { false }
    testLogging.showStandardStreams = true
}

// Meta de cobertura do doc 09: o domínio do jogo é onde um erro estraga a partida.
kover {
    // O Kover roda todas as tarefas de teste do módulo; sem isto o koverVerify do CI puxaria o
    // microbenchmark, justamente o que ficou fora do CI por depender da máquina
    currentProject {
        instrumentation {
            disabledForTestTasks.add("desempenho")
        }
    }
    reports {
        verify {
            rule {
                minBound(80)
            }
        }
    }
}

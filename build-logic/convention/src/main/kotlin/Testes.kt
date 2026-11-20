import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.gradle.kotlin.dsl.withType

/** Módulo com os utilitários de teste compartilhados (semente fixa, posições por FEN, dispatcher). */
private const val MODULO_TESTES = ":core:testes"

/**
 * Base de testes de todo módulo (passo 8, doc 09): JUnit 5, Kotest assertions e os utilitários
 * de `:core:testes`. Vale para módulos JVM e Android; nos Android, os testes unitários também
 * rodam na plataforma JUnit, então JUnit 5 e JUnit 4 (Robolectric) convivem no mesmo módulo.
 */
internal fun Project.configurarTestes() {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // A mensagem inteira da falha no log do CI: o validador do banco de falas explica cada erro nela
        testLogging {
            events(TestLogEvent.FAILED)
            exceptionFormat = TestExceptionFormat.FULL
        }
    }
    val bom = dependencies.platform(libs.biblioteca("junit-bom"))
    dependencies.add("testImplementation", bom)
    dependencies.add("testImplementation", libs.biblioteca("junit-jupiter"))
    dependencies.add("testImplementation", libs.biblioteca("kotest-assertions"))
    // O Gradle 9 não traz mais o lançador do JUnit Platform: precisa vir declarado
    dependencies.add("testRuntimeOnly", libs.biblioteca("junit-platform-launcher"))
    // O próprio :core:testes não depende de si mesmo
    if (path != MODULO_TESTES) {
        dependencies.add("testImplementation", dependencies.project(mapOf("path" to MODULO_TESTES)))
    }
}

/**
 * Extras dos testes unitários Android: Flow com Turbine e coroutines de teste, usados nos
 * testes de `ViewModel`.
 */
internal fun Project.configurarTestesAndroid() {
    configurarTestes()
    dependencies.add("testImplementation", libs.biblioteca("turbine"))
    dependencies.add("testImplementation", libs.biblioteca("kotlinx-coroutines-test"))
}

/**
 * Testes de telas Compose na JVM com Robolectric, sem emulador, para que rodem no CI.
 * O executor do Robolectric é JUnit 4; o motor Vintage o roda ao lado do JUnit 5.
 */
internal fun Project.configurarTestesCompose() {
    val bomJunit = dependencies.platform(libs.biblioteca("junit-bom"))
    val bomCompose = dependencies.platform(libs.biblioteca("androidx-compose-bom"))
    dependencies.add("testImplementation", bomCompose)
    dependencies.add("testImplementation", libs.biblioteca("androidx-compose-ui-test-junit4"))
    dependencies.add("testImplementation", libs.biblioteca("androidx-test-junit"))
    dependencies.add("testImplementation", libs.biblioteca("robolectric"))
    dependencies.add("testImplementation", libs.biblioteca("junit4"))
    dependencies.add("testRuntimeOnly", bomJunit)
    dependencies.add("testRuntimeOnly", libs.biblioteca("junit-vintage-engine"))
    // Atividade vazia que hospeda a tela no teste. Só nos testes: em debugImplementation ela
    // iria parar no APK de debug como atividade exportada
    dependencies.add("testImplementation", libs.biblioteca("androidx-compose-ui-test-manifest"))
    // O Robolectric simula descritores de arquivo do Android mexendo em internos do JDK, que o
    // JDK 17+ fecha por padrão ("module java.base does not export jdk.internal.access")
    tasks.withType<Test>().configureEach {
        jvmArgs(
            "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
            "--add-opens=java.base/java.io=ALL-UNNAMED",
        )
    }
}

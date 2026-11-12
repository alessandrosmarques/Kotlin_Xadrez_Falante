import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalDependency
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register

/*
 * Regras de dependência entre módulos (docs/04-arquitetura.md, passo 7).
 *
 * Feito em Gradle puro, sem biblioteca de teste de arquitetura: as regras são sobre o grafo de
 * módulos, que o Gradle já conhece, e assim não entra dependência nova no projeto (CLAUDE.md, regra 6).
 */

/** Configuração do plugin `com.android.test` que aponta o APK do app a ser testado (passo 22). */
private const val CONFIGURACAO_APP_TESTADO = "testedApks"

/** Utilitários de teste compartilhados (passo 8): qualquer módulo usa, mas só nos testes. */
private const val MODULO_DE_TESTES = ":core:testes"

/** Módulos Kotlin/JVM puros: sem Android, determinísticos e testados na JVM (CLAUDE.md, regra 2). */
private val MODULOS_PUROS = setOf(":core:regras", ":core:personalidade", ":core:dominio", MODULO_DE_TESTES)

/** Únicos módulos de que uma `feature` pode depender; nunca de outra `feature`. */
private val PERMITIDOS_PARA_FEATURE = setOf(":core:dominio", ":core:ui")

/** Grupos Maven que trazem o Android para dentro de um módulo. */
private val GRUPOS_ANDROID = listOf("androidx", "android", "com.android", "com.google.android")

/** Plugins que tornam um módulo Android. */
private val PLUGINS_ANDROID = listOf("com.android.application", "com.android.library", "com.android.base")

/** Configurações de ferramentas de qualidade: as dependências delas não vão para o código. */
private val CONFIGURACOES_DE_FERRAMENTA = listOf("detekt", "ktlint", "kover")

private const val SEPARADOR = "|"

/**
 * Registra a tarefa `verificarArquitetura` no módulo e a liga ao `check`.
 *
 * As dependências são lidas de forma preguiçosa ([Project.provider]) porque a configuração do
 * módulo só termina depois do plugin de convenção; com o *configuration cache* ligado, a tarefa
 * não pode consultar o [Project] durante a execução.
 */
internal fun Project.configurarArquitetura() {
    // Fora do bloco da tarefa: lá dentro, `path` seria o caminho da tarefa, e não o do módulo
    val caminhoDoModulo = path
    val tarefa = tasks.register<VerificarArquiteturaTask>("verificarArquitetura") {
        group = "verification"
        description = "Confere as regras de dependência entre módulos (docs/04-arquitetura.md)."
        modulo.set(caminhoDoModulo)
        ehAndroid.set(provider { PLUGINS_ANDROID.any { pluginManager.hasPlugin(it) } })
        dependenciasDeModulo.set(provider { coletarDependencias<ProjectDependency> { it.path } })
        dependenciasExternas.set(
            provider { coletarDependencias<ExternalDependency> { "${it.group}:${it.name}" } },
        )
    }
    tasks.matching { it.name == "check" }.configureEach { dependsOn(tarefa) }
}

/** Dependências declaradas do tipo [T], como `configuração|descrição`, fora das ferramentas de qualidade. */
private inline fun <reified T> Project.coletarDependencias(crossinline descrever: (T) -> String): List<String> =
    configurations
        .filterNot { configuracao -> CONFIGURACOES_DE_FERRAMENTA.any { configuracao.name.startsWith(it) } }
        .flatMap { configuracao ->
            configuracao.dependencies.filterIsInstance<T>().map { "${configuracao.name}$SEPARADOR${descrever(it)}" }
        }.distinct()
        .sorted()

/** Falha o build quando o módulo quebra alguma regra de dependência do doc 04. */
abstract class VerificarArquiteturaTask : DefaultTask() {
    /** Caminho Gradle do módulo verificado (ex.: `:core:regras`). */
    @get:Input
    abstract val modulo: Property<String>

    /** Se o módulo aplica um plugin Android. */
    @get:Input
    abstract val ehAndroid: Property<Boolean>

    /** Dependências de outros módulos, como `configuração|:caminho`. */
    @get:Input
    abstract val dependenciasDeModulo: ListProperty<String>

    /** Dependências externas, como `configuração|grupo:nome`. */
    @get:Input
    abstract val dependenciasExternas: ListProperty<String>

    /** Aplica as regras e lista todas as violações de uma vez, para corrigir tudo numa rodada só. */
    @TaskAction
    fun verificar() {
        val violacoes = violacoesDeArquitetura(
            modulo = modulo.get(),
            ehAndroid = ehAndroid.get(),
            dependenciasDeModulo = dependenciasDeModulo.get().map { it.dividir() },
            dependenciasExternas = dependenciasExternas.get().map { it.dividir() },
        )
        if (violacoes.isNotEmpty()) {
            throw GradleException(
                "Regras de arquitetura violadas em ${modulo.get()} (docs/04-arquitetura.md):\n" +
                    violacoes.joinToString("\n") { "  - $it" },
            )
        }
    }

    private fun String.dividir(): Pair<String, String> = substringBefore(SEPARADOR) to substringAfter(SEPARADOR)
}

/**
 * Regras de dependência do doc 04. Cada par é (configuração, alvo). Devolve as violações em texto.
 */
internal fun violacoesDeArquitetura(
    modulo: String,
    ehAndroid: Boolean,
    dependenciasDeModulo: List<Pair<String, String>>,
    dependenciasExternas: List<Pair<String, String>>,
): List<String> {
    val violacoes = mutableListOf<String>()
    val outrosModulos = dependenciasDeModulo.filter { (_, alvo) -> alvo != modulo }

    for ((configuracao, alvo) in outrosModulos) {
        when {
            alvo == MODULO_DE_TESTES && !ehConfiguracaoDeTeste(configuracao) ->
                violacoes += "$MODULO_DE_TESTES só entra nos testes ($configuracao → $alvo)"
            alvo == MODULO_DE_TESTES -> Unit
            // Os módulos de teste instrumentado (:benchmark, :e2e) instalam e controlam o app; não usam código dele
            alvo == ":app" && configuracao == CONFIGURACAO_APP_TESTADO -> Unit
            alvo == ":app" ->
                violacoes += "nenhum módulo pode depender de :app ($configuracao → $alvo)"
            modulo.startsWith(":feature:") && alvo !in PERMITIDOS_PARA_FEATURE ->
                violacoes += "uma feature só depende de ${PERMITIDOS_PARA_FEATURE.joinToString()} " +
                    "($configuracao → $alvo)"
            modulo.startsWith(":core:") && alvo.startsWith(":feature:") ->
                violacoes += "um módulo :core não depende de feature ($configuracao → $alvo)"
            modulo in MODULOS_PUROS && alvo !in MODULOS_PUROS ->
                violacoes += "módulo Kotlin/JVM puro só depende de outro módulo puro ($configuracao → $alvo)"
        }
    }

    if (modulo in MODULOS_PUROS) {
        if (ehAndroid) {
            violacoes += "módulo Kotlin/JVM puro não pode aplicar plugin Android"
        }
        for ((configuracao, coordenada) in dependenciasExternas) {
            val grupo = coordenada.substringBefore(":")
            if (GRUPOS_ANDROID.any { grupo == it || grupo.startsWith("$it.") }) {
                violacoes += "módulo Kotlin/JVM puro não depende de biblioteca Android ($configuracao → $coordenada)"
            }
        }
    }
    return violacoes
}

/** Configurações de teste: `testImplementation`, `debugUnitTestRuntimeClasspath`, `androidTestImplementation`… */
private fun ehConfiguracaoDeTeste(configuracao: String): Boolean =
    configuracao.startsWith("test") || configuracao.contains("Test")

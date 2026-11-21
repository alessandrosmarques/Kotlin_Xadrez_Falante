package io.github.alessandrosmarques.xadrezbruxo.dados

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.RepositorioDePartidasRoom
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val BANCO_DE_TESTE = "migracao-teste.db"

/**
 * Migrações do banco (doc 08) contra os esquemas exportados em `core/dados/schemas/`: as partidas
 * gravadas numa versão antiga chegam inteiras à versão atual.
 *
 * Usa o `AndroidSQLiteDriver`: o driver de compatibilidade do Room compara o caminho do banco com
 * `/` e recusa o caminho do Windows no Robolectric. O SQL das migrações é o mesmo nos dois.
 */
@RunWith(AndroidJUnit4::class)
class MigracoesTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val arquivo = contexto.getDatabasePath(BANCO_DE_TESTE)

    @get:Rule
    val ajudante =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = arquivo,
            driver = AndroidSQLiteDriver(),
            databaseClass = BancoXadrezBruxo::class,
        )

    @After
    fun apagarBanco() {
        contexto.deleteDatabase(BANCO_DE_TESTE)
    }

    @Test
    fun `deve trocar o nome do controle de tempo pelo codigo na versao 2`() {
        // Dado: partidas da versão 1, com o nome da constante gravado
        val v1 = ajudante.createDatabase(1)
        listOf("SEM_RELOGIO", "CINCO_MAIS_TRES", "DEZ_MAIS_CINCO", "QUINZE_MAIS_DEZ", "ESTRANHO")
            .forEach { v1.execSQL(inserirV1(it)) }
        v1.close()

        // Quando
        val v2 = ajudante.runMigrationsAndValidate(2, listOf(MIGRACAO_1_2))

        // Então
        val codigos = v2.textos("SELECT controleTempo FROM partida ORDER BY id")
        v2.close()
        codigos shouldContainExactly listOf("-", "300+3", "600+5", "900+10", "-")
    }

    @Test
    fun `deve abrir no app uma partida gravada na versao 1`() =
        runTest {
            // Dado
            ajudante.createDatabase(1).apply { execSQL(inserirV1("DEZ_MAIS_CINCO")) }.close()

            // Quando: o banco abre com todas as migrações e o esquema atual, como no app
            val banco =
                Room
                    .databaseBuilder(contexto, BancoXadrezBruxo::class.java, arquivo.absolutePath)
                    .setDriver(AndroidSQLiteDriver())
                    .addMigrations(*MIGRACOES)
                    .build()
            val repositorio = RepositorioDePartidasRoom(banco.partidaDao()) { 0L }

            // Então
            val salva = requireNotNull(repositorio.emAndamento())
            salva.controle shouldBe ControleDeTempo.DEZ_MAIS_CINCO
            salva.lances shouldContainExactly listOf("e2e4", "e7e5")
            salva.tempoBrancasMs shouldBe 590_000L
            repositorio
                .listar()
                .first()
                .single()
                .controle shouldBe ControleDeTempo.DEZ_MAIS_CINCO
            banco.close()
        }

    @Test
    fun `deve acrescentar a cor da IA vazia na versao 3 sem mexer nas partidas`() {
        // Dado: uma partida da versão 2 (modo local)
        ajudante.createDatabase(2).apply { execSQL(inserirV1("600+5")) }.close()

        // Quando
        val v3 = ajudante.runMigrationsAndValidate(3, listOf(MIGRACAO_2_3))

        // Então: a partida continua lá, e a coluna nova vem vazia
        val linhas = v3.textos("SELECT lancesUci || '|' || IFNULL(corIa, 'NULL') FROM partida")
        v3.close()
        linhas shouldContainExactly listOf("e2e4 e7e5|NULL")
    }

    @Test
    fun `deve acrescentar a personalidade vazia e a tabela do exercito na versao 4`() {
        // Dado: uma partida da versão 3
        ajudante.createDatabase(3).apply { execSQL(inserirV1("-")) }.close()

        // Quando
        val v4 = ajudante.runMigrationsAndValidate(4, listOf(MIGRACAO_3_4))

        // Então: a partida continua lá, sem personalidade, e o exército começa vazio
        val linhas = v4.textos("SELECT lancesUci || '|' || IFNULL(personalidade, 'NULL') FROM partida")
        val personagens = v4.textos("SELECT COUNT(*) FROM personagem")
        v4.close()
        linhas shouldContainExactly listOf("e2e4 e7e5|NULL")
        personagens shouldContainExactly listOf("0")
    }

    @Test
    fun `deve criar o perfil 1 na versao 5 sem mexer no exercito`() {
        // Dado: uma partida e um personagem da versão 4
        ajudante
            .createDatabase(4)
            .apply {
                execSQL(inserirV1("-"))
                execSQL("INSERT INTO personagem (perfilId, idPeca, confianca, xp) VALUES (1, 'rei-e1', 42, 7)")
            }.close()

        // Quando
        val v5 = ajudante.runMigrationsAndValidate(5, listOf(MIGRACAO_4_5))

        // Então: o perfil 1 existe, sem nome, e o exército continua dele
        val perfis = v5.textos("SELECT id || '|' || nome FROM perfil")
        val personagens = v5.textos("SELECT perfilId || '|' || confianca || '|' || xp FROM personagem")
        v5.close()
        perfis shouldContainExactly listOf("1|")
        personagens shouldContainExactly listOf("1|42|7")
    }

    @Test
    fun `deve criar a tabela dos apelidos vazia na versao 6`() {
        ajudante.createDatabase(5).apply { execSQL(inserirV1("-")) }.close()

        val v6 = ajudante.runMigrationsAndValidate(6, listOf(MIGRACAO_5_6))

        val apelidos = v6.textos("SELECT COUNT(*) FROM apelido")
        val partidas = v6.textos("SELECT COUNT(*) FROM partida")
        v6.close()
        apelidos shouldContainExactly listOf("0")
        partidas shouldContainExactly listOf("1")
    }

    @Test
    fun `deve criar a tabela das skins vazia na versao 7 sem mexer nos apelidos`() {
        ajudante
            .createDatabase(6)
            .apply {
                execSQL(inserirV1("-"))
                execSQL("INSERT INTO apelido (perfilId, idPeca, nome) VALUES (1, 'cavalo-g1', 'Relâmpago')")
            }.close()

        val v7 = ajudante.runMigrationsAndValidate(7, listOf(MIGRACAO_6_7))

        val skins = v7.textos("SELECT COUNT(*) FROM skin")
        val apelidos = v7.textos("SELECT idPeca || '|' || nome FROM apelido")
        v7.close()
        skins shouldContainExactly listOf("0")
        apelidos shouldContainExactly listOf("cavalo-g1|Relâmpago")
    }

    @Test
    fun `deve haver migracao da versao 1 ate a atual`() {
        ajudante.createDatabase(1).close()

        // Falha se faltar uma migração na cadeia ou se o esquema resultante não for o exportado
        ajudante.runMigrationsAndValidate(VERSAO_DO_BANCO, MIGRACOES.toList()).close()
    }

    /** Uma partida em andamento com o esquema da versão 1. */
    private fun inserirV1(controle: String): String =
        "INSERT INTO partida (modo, semente, fenInicial, lancesUci, controleTempo, girarTabuleiro, " +
            "tempoBrancasMs, tempoPretasMs, iniciadaEm, emAndamento) VALUES ('LOCAL', 7, " +
            "'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1', 'e2e4 e7e5', '$controle', 0, " +
            "590000, 600000, 1000, 1)"

    /** A primeira coluna de cada linha da [consulta]. */
    private fun SQLiteConnection.textos(consulta: String): List<String> =
        prepare(consulta).use { comando ->
            buildList { while (comando.step()) add(comando.getText(0)) }
        }
}

package io.github.alessandrosmarques.xadrezbruxo.dados

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL

/**
 * Migração feita só de comandos SQL. Implementa as duas APIs do Room: a do banco (`SupportSQLite`,
 * usada pelo app) e a de conexão (`SQLiteDriver`, usada pelo teste na JVM), com o mesmo SQL.
 */
private class MigracaoSql(
    deVersao: Int,
    paraVersao: Int,
    private val comandos: List<String>,
) : Migration(deVersao, paraVersao) {
    override fun migrate(db: SupportSQLiteDatabase) = comandos.forEach(db::execSQL)

    override fun migrate(connection: SQLiteConnection) = comandos.forEach(connection::execSQL)
}

/**
 * Versão 1 → 2 (passo 29.1): `partida.controleTempo` deixa de guardar o nome da constante do
 * `ControleDeTempo` e passa a guardar o código estável (`TimeControl` do PGN).
 *
 * Os valores ficam escritos aqui, sem usar o enum: a migração é uma foto do banco naquela versão e
 * não pode mudar quando o código mudar. Nome desconhecido vira `-` (sem relógio), como antes.
 */
val MIGRACAO_1_2: Migration =
    MigracaoSql(
        deVersao = 1,
        paraVersao = 2,
        comandos =
            listOf(
                """
                UPDATE partida SET controleTempo = CASE controleTempo
                    WHEN 'CINCO_MAIS_TRES' THEN '300+3'
                    WHEN 'DEZ_MAIS_CINCO' THEN '600+5'
                    WHEN 'QUINZE_MAIS_DEZ' THEN '900+10'
                    ELSE '-'
                END
                """.trimIndent(),
            ),
    )

/**
 * Versão 2 → 3 (passo 33): a coluna `partida.corIa` guarda a cor do computador no modo contra a
 * IA (`brancas` ou `pretas`). As partidas antigas são todas do modo local e ficam com `NULL`.
 */
val MIGRACAO_2_3: Migration =
    MigracaoSql(
        deVersao = 2,
        paraVersao = 3,
        comandos = listOf("ALTER TABLE partida ADD COLUMN corIa TEXT"),
    )

/**
 * 3 → 4 (passo 42): a personalidade da partida (texto do `FormatoDaPersonalidade`, vazio nas
 * partidas antigas, que abrem com uma personalidade nova) e a tabela do exército guardado. O SQL
 * é o do esquema exportado, escrito aqui para a migração não mudar com o código.
 */
val MIGRACAO_3_4: Migration =
    MigracaoSql(
        deVersao = 3,
        paraVersao = 4,
        comandos =
            listOf(
                "ALTER TABLE partida ADD COLUMN personalidade TEXT",
                "CREATE TABLE IF NOT EXISTS `personagem` (`perfilId` INTEGER NOT NULL, `idPeca` TEXT NOT NULL, " +
                    "`confianca` INTEGER NOT NULL, `xp` INTEGER NOT NULL, PRIMARY KEY(`perfilId`, `idPeca`))",
            ),
    )

/**
 * 4 → 5 (passo 53): a tabela dos perfis, com o perfil 1 sem nome (a tela mostra "Jogador 1"). O
 * exército e as partidas de antes ficam com ele: o exército já está no perfil 1, e a partida sem
 * perfil gravado é lida como do perfil 1.
 */
val MIGRACAO_4_5: Migration =
    MigracaoSql(
        deVersao = 4,
        paraVersao = 5,
        comandos =
            listOf(
                "CREATE TABLE IF NOT EXISTS `perfil` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`nome` TEXT NOT NULL)",
                INSERIR_PERFIL_PADRAO,
            ),
    )

/** 5 → 6 (passo 54): os apelidos dos personagens, por perfil (RF-42). */
val MIGRACAO_5_6: Migration =
    MigracaoSql(
        deVersao = 5,
        paraVersao = 6,
        comandos =
            listOf(
                "CREATE TABLE IF NOT EXISTS `apelido` (`perfilId` INTEGER NOT NULL, `idPeca` TEXT NOT NULL, " +
                    "`nome` TEXT NOT NULL, PRIMARY KEY(`perfilId`, `idPeca`))",
            ),
    )

/** 6 → 7 (passo 56): as skins dos personagens, por perfil (RF-41); sem linha, a clássica. */
val MIGRACAO_6_7: Migration =
    MigracaoSql(
        deVersao = 6,
        paraVersao = 7,
        comandos =
            listOf(
                "CREATE TABLE IF NOT EXISTS `skin` (`perfilId` INTEGER NOT NULL, `idPeca` TEXT NOT NULL, " +
                    "`skin` TEXT NOT NULL, PRIMARY KEY(`perfilId`, `idPeca`))",
            ),
    )

/**
 * Todas as migrações, em ordem. Não há `fallbackToDestructiveMigration`: sem migração, o app
 * falha em vez de apagar as partidas do jogador sem avisar. Cada versão nova entra aqui, com teste
 * no `MigracoesTest`.
 */
val MIGRACOES: Array<Migration> =
    arrayOf(MIGRACAO_1_2, MIGRACAO_2_3, MIGRACAO_3_4, MIGRACAO_4_5, MIGRACAO_5_6, MIGRACAO_6_7)

/** O SQL que cria o perfil 1, o mesmo da migração 4 → 5. */
private const val INSERIR_PERFIL_PADRAO = "INSERT INTO perfil (id, nome) VALUES (1, '')"

/**
 * Num banco novo (app instalado depois do passo 53), o Room cria as tabelas sem passar pelas
 * migrações: o perfil 1 é criado aqui, como na migração 4 → 5.
 */
object CriarPerfilPadrao : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.execSQL(INSERIR_PERFIL_PADRAO)
    }

    override fun onCreate(connection: SQLiteConnection) {
        connection.execSQL(INSERIR_PERFIL_PADRAO)
    }
}

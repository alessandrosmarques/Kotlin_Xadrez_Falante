package io.github.alessandrosmarques.xadrezbruxo.dados

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaDao
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaEntidade

/** Nome do arquivo do banco no aparelho. */
const val NOME_DO_BANCO = "xadrezbruxo.db"

/** Versão atual do esquema; subir exige migração em `Migracoes.kt` e esquema novo em `schemas/`. */
const val VERSAO_DO_BANCO = 3

/**
 * Banco do app (doc 08). Cada versão nova exporta o esquema para `core/dados/schemas/` e precisa
 * de migração testada (`Migracoes.kt`); perfis, personagens e eventos entram nos passos 38 e 39.
 */
@Database(entities = [PartidaEntidade::class], version = VERSAO_DO_BANCO, exportSchema = true)
abstract class BancoXadrezBruxo : RoomDatabase() {
    /** Partidas. */
    abstract fun partidaDao(): PartidaDao
}

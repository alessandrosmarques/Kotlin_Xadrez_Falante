package io.github.alessandrosmarques.xadrezbruxo.dados

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaDao
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaEntidade
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PersonagemEntidade
import io.github.alessandrosmarques.xadrezbruxo.dados.perfil.PerfilDao
import io.github.alessandrosmarques.xadrezbruxo.dados.perfil.PerfilEntidade

/** Nome do arquivo do banco no aparelho. */
const val NOME_DO_BANCO = "xadrezbruxo.db"

/** Versão atual do esquema; subir exige migração em `Migracoes.kt` e esquema novo em `schemas/`. */
const val VERSAO_DO_BANCO = 5

/**
 * Banco do app (doc 08). Cada versão nova exporta o esquema para `core/dados/schemas/` e precisa
 * de migração testada (`Migracoes.kt`). Personagens desde a versão 4 (passo 42); perfis na 5 (passo 53).
 */
@Database(
    entities = [PartidaEntidade::class, PersonagemEntidade::class, PerfilEntidade::class],
    version = VERSAO_DO_BANCO,
    exportSchema = true,
)
abstract class BancoXadrezBruxo : RoomDatabase() {
    /** Partidas. */
    abstract fun partidaDao(): PartidaDao

    /** Perfis (passo 53). */
    abstract fun perfilDao(): PerfilDao
}

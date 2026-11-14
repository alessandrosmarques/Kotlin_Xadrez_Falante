package io.github.alessandrosmarques.xadrezbruxo.dados

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaDao
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.RepositorioDePartidasRoom
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import javax.inject.Singleton

/** Banco e DAOs: um banco só para o app inteiro. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloBanco {
    /** O banco Room do app. */
    @Provides
    @Singleton
    fun banco(
        @ApplicationContext contexto: Context,
    ): BancoXadrezBruxo =
        Room
            .databaseBuilder(contexto, BancoXadrezBruxo::class.java, NOME_DO_BANCO)
            .apply { MIGRACOES.forEach { addMigrations(it) } }
            .build()

    /** Acesso às partidas. */
    @Provides
    fun partidaDao(banco: BancoXadrezBruxo): PartidaDao = banco.partidaDao()
}

/** Liga as interfaces de repositório do domínio às implementações com Room (doc 04). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloRepositorios {
    /** Partidas gravadas no Room. */
    @Binds
    @Singleton
    abstract fun partidas(repositorio: RepositorioDePartidasRoom): RepositorioDePartidas
}

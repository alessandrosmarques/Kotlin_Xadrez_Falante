package io.github.alessandrosmarques.xadrezbruxo.dados

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dados.config.RepositorioDeConfiguracoesDataStore
import io.github.alessandrosmarques.xadrezbruxo.dados.exercito.ExercitoDao
import io.github.alessandrosmarques.xadrezbruxo.dados.exercito.RepositorioDoExercitoRoom
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaDao
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.RepositorioDePartidasRoom
import io.github.alessandrosmarques.xadrezbruxo.dados.perfil.PerfilDao
import io.github.alessandrosmarques.xadrezbruxo.dados.perfil.RepositorioDePerfisRoom
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.RepositorioDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.RepositorioDePerfis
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
            .addCallback(CriarPerfilPadrao)
            .build()

    /** Acesso às partidas. */
    @Provides
    fun partidaDao(banco: BancoXadrezBruxo): PartidaDao = banco.partidaDao()

    /** Acesso aos perfis (passo 53). */
    @Provides
    fun perfilDao(banco: BancoXadrezBruxo): PerfilDao = banco.perfilDao()

    /** Apelidos e reinício do exército (passo 54). */
    @Provides
    fun exercitoDao(banco: BancoXadrezBruxo): ExercitoDao = banco.exercitoDao()

    /** As configurações (passo 52): um arquivo só, em `files/datastore/configuracoes.preferences_pb`. */
    @Provides
    @Singleton
    fun configuracoes(
        @ApplicationContext contexto: Context,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create { contexto.preferencesDataStoreFile("configuracoes") }
}

/** Liga as interfaces de repositório do domínio às implementações com Room (doc 04). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ModuloRepositorios {
    /** Partidas gravadas no Room. */
    @Binds
    @Singleton
    abstract fun partidas(repositorio: RepositorioDePartidasRoom): RepositorioDePartidas

    /** Apelidos, reinício e histórico do exército no Room (passo 54). */
    @Binds
    @Singleton
    abstract fun exercito(repositorio: RepositorioDoExercitoRoom): RepositorioDoExercito

    /** Perfis no Room (passo 53). */
    @Binds
    @Singleton
    abstract fun perfis(repositorio: RepositorioDePerfisRoom): RepositorioDePerfis

    /** Configurações no DataStore. */
    @Binds
    @Singleton
    abstract fun configuracoes(repositorio: RepositorioDeConfiguracoesDataStore): RepositorioDeConfiguracoes
}

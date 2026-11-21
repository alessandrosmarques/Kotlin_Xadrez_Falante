package io.github.alessandrosmarques.xadrezbruxo.dados.config

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** As chaves gravadas: nomes estáveis, nunca o nome de uma propriedade Kotlin (doc 08). */
private val GUIA_VISTO = booleanPreferencesKey("guiaVisto")
private val PERFIL_ATIVO = longPreferencesKey("perfilAtivo")

/** As configurações gravadas, com o padrão no que falta. */
private fun Preferences.paraConfiguracoes(): Configuracoes =
    Configuracoes(
        guiaVisto = this[GUIA_VISTO] ?: false,
        perfilAtivo = this[PERFIL_ATIVO] ?: PERFIL_PADRAO,
    )

/** As configurações no DataStore Preferences (doc 08): o que falta fica no padrão. */
class RepositorioDeConfiguracoesDataStore
    @Inject
    constructor(private val dataStore: DataStore<Preferences>) :
    RepositorioDeConfiguracoes {
        override val configuracoes: Flow<Configuracoes> =
            dataStore.data.map { it.paraConfiguracoes() }

        override suspend fun atualizar(mudanca: (Configuracoes) -> Configuracoes) {
            dataStore.edit { preferencias ->
                val novas = mudanca(preferencias.paraConfiguracoes())
                preferencias[GUIA_VISTO] = novas.guiaVisto
                preferencias[PERFIL_ATIVO] = novas.perfilAtivo
            }
        }
    }

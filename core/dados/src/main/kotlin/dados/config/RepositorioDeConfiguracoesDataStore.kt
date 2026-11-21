package io.github.alessandrosmarques.xadrezbruxo.dados.config

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** As chaves gravadas: nomes estáveis, nunca o nome de uma propriedade Kotlin (doc 08). */
private val GUIA_VISTO = booleanPreferencesKey("guiaVisto")

/** As configurações no DataStore Preferences (doc 08): o que falta fica no padrão. */
class RepositorioDeConfiguracoesDataStore
    @Inject
    constructor(private val dataStore: DataStore<Preferences>) :
    RepositorioDeConfiguracoes {
        override val configuracoes: Flow<Configuracoes> =
            dataStore.data.map { preferencias ->
                Configuracoes(guiaVisto = preferencias[GUIA_VISTO] ?: false)
            }

        override suspend fun atualizar(mudanca: (Configuracoes) -> Configuracoes) {
            dataStore.edit { preferencias ->
                val atuais = Configuracoes(guiaVisto = preferencias[GUIA_VISTO] ?: false)
                val novas = mudanca(atuais)
                preferencias[GUIA_VISTO] = novas.guiaVisto
            }
        }
    }

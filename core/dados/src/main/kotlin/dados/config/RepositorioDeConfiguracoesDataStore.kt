package io.github.alessandrosmarques.xadrezbruxo.dados.config

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** As chaves gravadas: nomes estáveis, nunca o nome de uma propriedade Kotlin (doc 08). */
private val GUIA_VISTO = booleanPreferencesKey("guiaVisto")
private val PERFIL_ATIVO = longPreferencesKey("perfilAtivo")
private val FREQUENCIA_FALAS = stringPreferencesKey("frequenciaFalas")
private val AUDIO_DAS_FALAS = booleanPreferencesKey("audioDasFalas")
private val RECUSAS_ATIVAS = booleanPreferencesKey("recusasAtivas")
private val GIRAR_TABULEIRO = booleanPreferencesKey("girarTabuleiro")
private val REDUZIR_ANIMACOES = booleanPreferencesKey("reduzirAnimacoes")
private val TEMA_TABULEIRO = stringPreferencesKey("temaTabuleiro")

/** As configurações gravadas, com o padrão no que falta. */
private fun Preferences.paraConfiguracoes(): Configuracoes =
    Configuracoes(
        guiaVisto = this[GUIA_VISTO] ?: false,
        perfilAtivo = this[PERFIL_ATIVO] ?: PERFIL_PADRAO,
        frequenciaDeFalas = FrequenciaDeFalas.doCodigo(this[FREQUENCIA_FALAS]),
        audioDasFalas = this[AUDIO_DAS_FALAS] ?: false,
        recusasLigadas = this[RECUSAS_ATIVAS] ?: true,
        girarTabuleiro = this[GIRAR_TABULEIRO] ?: false,
        reduzirAnimacoes = this[REDUZIR_ANIMACOES] ?: false,
        temaDoTabuleiro = TemaDoTabuleiro.doCodigo(this[TEMA_TABULEIRO]),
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
                preferencias[FREQUENCIA_FALAS] = novas.frequenciaDeFalas.codigo
                preferencias[AUDIO_DAS_FALAS] = novas.audioDasFalas
                preferencias[RECUSAS_ATIVAS] = novas.recusasLigadas
                preferencias[GIRAR_TABULEIRO] = novas.girarTabuleiro
                preferencias[REDUZIR_ANIMACOES] = novas.reduzirAnimacoes
                preferencias[TEMA_TABULEIRO] = novas.temaDoTabuleiro.codigo
            }
        }
    }

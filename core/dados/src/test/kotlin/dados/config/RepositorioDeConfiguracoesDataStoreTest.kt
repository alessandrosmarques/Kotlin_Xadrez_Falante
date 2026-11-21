package io.github.alessandrosmarques.xadrezbruxo.dados.config

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * As configurações no DataStore (passo 52): o padrão sem arquivo, e o que foi gravado volta. JUnit 4,
 * como os outros testes deste módulo.
 */
class RepositorioDeConfiguracoesDataStoreTest {
    @get:Rule
    val pasta = TemporaryFolder()

    @Test
    fun `deve comecar sem guia visto e guardar quando ele e visto`() {
        runBlocking {
            val escopo = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val arquivo = File(pasta.root, "configuracoes.preferences_pb")
            val repositorio =
                RepositorioDeConfiguracoesDataStore(PreferenceDataStoreFactory.create(scope = escopo) { arquivo })

            val antes = repositorio.configuracoes.first()
            repositorio.atualizar { it.copy(guiaVisto = true) }
            val depois = repositorio.configuracoes.first()
            escopo.cancel()

            antes.guiaVisto shouldBe false
            depois.guiaVisto shouldBe true
        }
    }

    /** Critério do passo 55: toda configuração continua valendo depois de reiniciar o app. */
    @Test
    fun `deve manter todas as configuracoes ao reabrir o arquivo`() {
        runBlocking {
            val arquivo = File(pasta.root, "configuracoes.preferences_pb")
            val mudadas =
                Configuracoes(
                    guiaVisto = true,
                    perfilAtivo = 3L,
                    frequenciaDeFalas = FrequenciaDeFalas.POUCA,
                    audioDasFalas = true,
                    recusasLigadas = false,
                    girarTabuleiro = true,
                    reduzirAnimacoes = true,
                    temaDoTabuleiro = TemaDoTabuleiro.NOITE,
                )
            val primeiro = CoroutineScope(Dispatchers.IO + SupervisorJob())
            RepositorioDeConfiguracoesDataStore(PreferenceDataStoreFactory.create(scope = primeiro) { arquivo })
                .atualizar { mudadas }
            primeiro.cancel()

            // Outro DataStore no mesmo arquivo: como o app aberto de novo
            val segundo = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val lidas =
                RepositorioDeConfiguracoesDataStore(PreferenceDataStoreFactory.create(scope = segundo) { arquivo })
                    .configuracoes
                    .first()
            segundo.cancel()

            lidas shouldBe mudadas
        }
    }
}

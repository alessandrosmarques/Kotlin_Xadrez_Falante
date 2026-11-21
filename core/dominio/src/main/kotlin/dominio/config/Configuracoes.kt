package io.github.alessandrosmarques.xadrezbruxo.dominio.config

import kotlinx.coroutines.flow.Flow

/**
 * As configurações do jogador (doc 08), guardadas no aparelho.
 *
 * @property guiaVisto a primeira partida guiada já foi vista ou pulada (passo 52).
 */
data class Configuracoes(val guiaVisto: Boolean = false)

/** Onde as configurações ficam (DataStore no `:core:dados`). */
interface RepositorioDeConfiguracoes {
    /** As configurações atuais, e de novo a cada mudança. */
    val configuracoes: Flow<Configuracoes>

    /** Muda as configurações de uma vez (a [mudanca] recebe as atuais). */
    suspend fun atualizar(mudanca: (Configuracoes) -> Configuracoes)
}

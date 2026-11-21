package io.github.alessandrosmarques.xadrezbruxo.dominio.config

import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import kotlinx.coroutines.flow.Flow

/**
 * As configurações do jogador (doc 08), guardadas no aparelho.
 *
 * @property guiaVisto a primeira partida guiada já foi vista ou pulada (passo 52).
 * @property perfilAtivo o perfil que joga agora (passo 53).
 */
data class Configuracoes(
    val guiaVisto: Boolean = false,
    val perfilAtivo: Long = PERFIL_PADRAO,
)

/** Onde as configurações ficam (DataStore no `:core:dados`). */
interface RepositorioDeConfiguracoes {
    /** As configurações atuais, e de novo a cada mudança. */
    val configuracoes: Flow<Configuracoes>

    /** Muda as configurações de uma vez (a [mudanca] recebe as atuais). */
    suspend fun atualizar(mudanca: (Configuracoes) -> Configuracoes)
}

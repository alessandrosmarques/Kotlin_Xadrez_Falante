package io.github.alessandrosmarques.xadrezbruxo.dominio.exercito

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.flow.Flow

/** Tamanho máximo do apelido de um personagem, para caber no painel e no balão. */
const val TAMANHO_DO_APELIDO = 20

/**
 * O resumo do exército de um perfil (passo 54, RF-40): as partidas contra a IA que ele jogou até o
 * fim e como elas acabaram.
 */
data class HistoricoDoExercito(
    val vitorias: Int = 0,
    val empates: Int = 0,
    val derrotas: Int = 0,
) {
    /** Partidas que terminaram. */
    val partidas: Int
        get() = vitorias + empates + derrotas
}

/**
 * O que o jogador muda no exército fora da partida: os apelidos (passo 54, RF-42), as skins
 * (passo 56, RF-41) e o reinício (RF-45). O exército em si (confiança e XP) é o do
 * `RepositorioDePartidas`.
 */
interface RepositorioDoExercito {
    /** Os apelidos dados pelo [perfilId], e de novo a cada mudança. */
    fun apelidos(perfilId: Long): Flow<Map<IdPersonagem, String>>

    /**
     * Dá ao personagem [id] o apelido [nome] (sem os espaços das pontas e no máximo
     * [TAMANHO_DO_APELIDO] caracteres); vazio, ele volta ao nome do elenco.
     */
    suspend fun renomear(
        perfilId: Long,
        id: IdPersonagem,
        nome: String,
    )

    /** As skins escolhidas pelo [perfilId], e de novo a cada mudança; quem não está usa a clássica. */
    fun skins(perfilId: Long): Flow<Map<IdPersonagem, SkinDaPeca>>

    /** Veste os personagens [ids] com a [skin]: um só, ou o exército inteiro de uma vez. */
    suspend fun trocarSkin(
        perfilId: Long,
        ids: Collection<IdPersonagem>,
        skin: SkinDaPeca,
    )

    /**
     * Zera a confiança e o XP do exército do [perfilId] (RF-45): a próxima partida começa com um
     * exército novo. Os apelidos e as skins ficam.
     */
    suspend fun reiniciar(perfilId: Long)

    /** As partidas do [perfilId] contra a IA que terminaram. */
    suspend fun historico(perfilId: Long): HistoricoDoExercito
}

/** O apelido como fica gravado. */
fun apelidoLimpo(nome: String): String = nome.trim().take(TAMANHO_DO_APELIDO)

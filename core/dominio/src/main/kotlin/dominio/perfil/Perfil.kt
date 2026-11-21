package io.github.alessandrosmarques.xadrezbruxo.dominio.perfil

import kotlinx.coroutines.flow.Flow

/** O perfil que existe desde a primeira abertura do app; o exército de antes dos perfis é dele. */
const val PERFIL_PADRAO = 1L

/** Quantos perfis o aparelho guarda (RF-13). */
const val MAXIMO_DE_PERFIS = 4

/** Tamanho máximo do nome do perfil, para caber no menu. */
const val TAMANHO_DO_NOME = 20

/**
 * Um jogador do aparelho (passo 53, RF-13), com o seu próprio exército.
 *
 * @property nome o nome dado pelo jogador; vazio, a tela mostra "Jogador N".
 */
data class Perfil(
    val id: Long,
    val nome: String,
)

/** Onde os perfis ficam (Room no `:core:dados`). */
interface RepositorioDePerfis {
    /** Os perfis, do mais antigo para o mais novo, e de novo a cada mudança. */
    fun perfis(): Flow<List<Perfil>>

    /**
     * Cria um perfil com o [nome] (sem os espaços das pontas e no máximo [TAMANHO_DO_NOME]
     * caracteres). `null` se já há [MAXIMO_DE_PERFIS].
     */
    suspend fun criar(nome: String): Perfil?
}

/** O nome como fica gravado: sem os espaços das pontas e no tamanho máximo. */
fun nomeDePerfil(nome: String): String = nome.trim().take(TAMANHO_DO_NOME)

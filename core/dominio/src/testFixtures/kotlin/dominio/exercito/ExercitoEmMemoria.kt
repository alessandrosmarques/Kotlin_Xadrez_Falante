package io.github.alessandrosmarques.xadrezbruxo.dominio.exercito

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Dublê do exército (passo 54): os apelidos na memória; reiniciar apaga o exército do perfil no
 * [partidas] (o dublê das partidas), se vier.
 */
class ExercitoEmMemoria(
    private val partidas: RepositorioEmMemoria? = null,
    var historicoDe: (Long) -> HistoricoDoExercito = { HistoricoDoExercito() },
) : RepositorioDoExercito {
    private val todos = MutableStateFlow<Map<Long, Map<IdPersonagem, String>>>(emptyMap())

    private val skins = MutableStateFlow<Map<Long, Map<IdPersonagem, SkinDaPeca>>>(emptyMap())

    /** Os perfis reiniciados, em ordem. */
    val reiniciados = mutableListOf<Long>()

    override fun apelidos(perfilId: Long): Flow<Map<IdPersonagem, String>> = todos.map { it[perfilId].orEmpty() }

    override suspend fun renomear(
        perfilId: Long,
        id: IdPersonagem,
        nome: String,
    ) {
        val limpo = apelidoLimpo(nome)
        val doPerfil = todos.value[perfilId].orEmpty()
        todos.value = todos.value + (perfilId to if (limpo.isEmpty()) doPerfil - id else doPerfil + (id to limpo))
    }

    override fun skins(perfilId: Long): Flow<Map<IdPersonagem, SkinDaPeca>> = skins.map { it[perfilId].orEmpty() }

    override suspend fun trocarSkin(
        perfilId: Long,
        ids: Collection<IdPersonagem>,
        skin: SkinDaPeca,
    ) {
        // Como no Room, a clássica não é guardada: é o que vale sem escolha
        val doPerfil = skins.value[perfilId].orEmpty()
        val novas = if (skin == SkinDaPeca.CLASSICA) doPerfil - ids.toSet() else doPerfil + ids.associateWith { skin }
        skins.value = skins.value + (perfilId to novas)
    }

    override suspend fun reiniciar(perfilId: Long) {
        reiniciados += perfilId
        partidas?.exercitos?.remove(perfilId)
    }

    override suspend fun historico(perfilId: Long): HistoricoDoExercito = historicoDe(perfilId)
}

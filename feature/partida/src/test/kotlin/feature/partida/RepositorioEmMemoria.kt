package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Repositório de partidas em memória para os testes da tela e do ViewModel: mesmo contrato do
 * Room (uma em andamento, a anterior vira interrompida), sem banco.
 */
class RepositorioEmMemoria : RepositorioDePartidas {
    /** Partidas gravadas, por id, e se cada uma está em andamento. */
    private val partidas = MutableStateFlow<Map<Long, Pair<PartidaSalva, Boolean>>>(emptyMap())

    /** Todas as partidas gravadas, para conferir nos testes. */
    val gravadas: List<PartidaSalva>
        get() = partidas.value.values.map { it.first }

    override suspend fun iniciar(partida: PartidaSalva): Long {
        val id = (partidas.value.keys.maxOrNull() ?: 0L) + 1
        val interrompidas = partidas.value.mapValues { (_, par) -> par.first to false }
        partidas.value = interrompidas + (id to (partida.copy(id = id) to (partida.resultado == null)))
        return id
    }

    override suspend fun salvar(partida: PartidaSalva) {
        partidas.value = partidas.value + (partida.id to (partida to (partida.resultado == null)))
    }

    override suspend fun buscar(id: Long): PartidaSalva? = partidas.value[id]?.first

    override suspend fun emAndamento(): PartidaSalva? =
        partidas.value.values
            .filter { it.second }
            .maxByOrNull { it.first.id }
            ?.first

    override fun existeEmAndamento(): Flow<Boolean> = partidas.map { mapa -> mapa.values.any { it.second } }
}

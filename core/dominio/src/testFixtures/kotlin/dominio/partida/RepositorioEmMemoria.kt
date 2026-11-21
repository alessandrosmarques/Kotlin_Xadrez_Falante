package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Repositório de partidas em memória para os testes das telas e dos ViewModels (test fixtures do
 * `:core:dominio`): mesmo contrato do Room (uma em andamento, a anterior vira interrompida, lista da
 * mais recente para a mais antiga), sem banco.
 *
 * @param agora hora de início de cada partida, em milissegundos.
 */
class RepositorioEmMemoria(private val agora: () -> Long = { 0L }) : RepositorioDePartidas {
    private val inicios = mutableMapOf<Long, Long>()

    /** Partidas gravadas, por id, e se cada uma está em andamento. */
    private val partidas = MutableStateFlow<Map<Long, Pair<PartidaSalva, Boolean>>>(emptyMap())

    /** Todas as partidas gravadas, para conferir nos testes. */
    val gravadas: List<PartidaSalva>
        get() = partidas.value.values.map { it.first }

    override suspend fun iniciar(partida: PartidaSalva): Long {
        val id = (partidas.value.keys.maxOrNull() ?: 0L) + 1
        inicios[id] = agora()
        val interrompidas = partidas.value.mapValues { (_, par) -> par.first to false }
        partidas.value = interrompidas + (id to (partida.copy(id = id) to (partida.resultado == null)))
        return id
    }

    /** Os exércitos guardados, por perfil (passos 42 e 53). */
    val exercitos = mutableMapOf<Long, ExercitoSalvo>()

    /** O exército do perfil padrão; o teste pode pôr um antes de abrir a partida. */
    var exercitoGuardado: ExercitoSalvo?
        get() = exercitos[PERFIL_PADRAO]
        set(valor) {
            if (valor == null) exercitos -= PERFIL_PADRAO else exercitos[PERFIL_PADRAO] = valor
        }

    override suspend fun salvar(
        partida: PartidaSalva,
        exercito: ExercitoSalvo?,
    ) {
        partidas.value = partidas.value + (partida.id to (partida to (partida.resultado == null)))
        if (exercito != null) exercitos[partida.perfilId] = exercito
    }

    override suspend fun exercito(perfilId: Long): ExercitoSalvo? = exercitos[perfilId]

    override suspend fun buscar(id: Long): PartidaSalva? = partidas.value[id]?.first

    override suspend fun emAndamento(): PartidaSalva? =
        partidas.value.values
            .filter { it.second }
            .maxByOrNull { it.first.id }
            ?.first

    override fun existeEmAndamento(): Flow<Boolean> = partidas.map { mapa -> mapa.values.any { it.second } }

    override fun listar(): Flow<List<ResumoDePartida>> =
        partidas.map { mapa ->
            mapa.values
                .map { (partida, emAndamento) ->
                    ResumoDePartida(
                        id = partida.id,
                        iniciadaEm = inicios[partida.id] ?: 0L,
                        controle = partida.controle,
                        meiosLances = partida.lances.size,
                        resultado = partida.resultado,
                        emAndamento = emAndamento,
                    )
                }.sortedWith(compareByDescending<ResumoDePartida> { it.iniciadaEm }.thenByDescending { it.id })
        }
}

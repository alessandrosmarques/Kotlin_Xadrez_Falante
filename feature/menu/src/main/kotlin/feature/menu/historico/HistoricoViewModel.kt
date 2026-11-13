package io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ExportarPgn
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.NomesDoPgn
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResumoDePartida
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Tempo que a lista continua ativa depois que a tela some (rotação não refaz a consulta). */
private const val ESPERA_AO_SAIR_MS = 5_000L

/**
 * Histórico de partidas (passo 28, RF-08): lista as partidas gravadas e monta o PGN para
 * compartilhar. O PGN sai do domínio ([ExportarPgn]); aqui só se busca a partida e se escolhe o fuso
 * da data.
 *
 * @property partidas a lista, da mais recente para a mais antiga; `null` enquanto carrega.
 */
@HiltViewModel
class HistoricoViewModel
    @Inject
    constructor(private val repositorio: RepositorioDePartidas) : ViewModel() {
        private val exportarPgn = ExportarPgn()

        /** Fuso da data do PGN; o do aparelho, trocado nos testes. */
        internal var fuso: ZoneId = ZoneId.systemDefault()

        val partidas: StateFlow<List<ResumoDePartida>?> =
            repositorio
                .listar()
                .map<List<ResumoDePartida>, List<ResumoDePartida>?> { it }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = null)

        /** PGN da partida [id], ou `null` se ela sumiu ou o registro está corrompido. */
        suspend fun pgnDa(
            id: Long,
            nomes: NomesDoPgn,
        ): String? {
            val partida = repositorio.buscar(id) ?: return null
            return exportarPgn(partida, dataDe(id), nomes)
        }

        /** Um PGN com todas as partidas, da mais antiga para a mais recente, como num livro de partidas. */
        suspend fun pgnDeTodas(nomes: NomesDoPgn): String {
            val resumos = repositorio.listar().first().reversed()
            val partidas = resumos.mapNotNull { resumo -> repositorio.buscar(resumo.id)?.let { it to data(resumo) } }
            return exportarPgn(partidas, nomes)
        }

        private suspend fun dataDe(id: Long): LocalDate? =
            repositorio
                .listar()
                .first()
                .firstOrNull { it.id == id }
                ?.let(::data)

        private fun data(resumo: ResumoDePartida): LocalDate =
            Instant.ofEpochMilli(resumo.iniciadaEm).atZone(fuso).toLocalDate()
    }

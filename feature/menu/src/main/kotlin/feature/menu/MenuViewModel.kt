package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Tempo que o fluxo continua ativo depois que a tela some (rotação não reinicia a consulta). */
private const val ESPERA_AO_SAIR_MS = 5_000L

/**
 * Menu inicial: observa se há partida em andamento gravada (passo 27), para mostrar
 * "Continuar partida". O Room reemite a cada gravação, então voltar da partida já atualiza o menu.
 */
@HiltViewModel
class MenuViewModel
    @Inject
    constructor(repositorio: RepositorioDePartidas) : ViewModel() {
        /** Se há partida para continuar. */
        val podeContinuar: StateFlow<Boolean> =
            repositorio
                .existeEmAndamento()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = false)
    }

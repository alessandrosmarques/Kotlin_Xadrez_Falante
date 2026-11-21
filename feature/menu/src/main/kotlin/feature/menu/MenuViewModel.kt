package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.NivelIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.RepositorioDePerfis
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Tempo que o fluxo continua ativo depois que a tela some (rotação não reinicia a consulta). */
private const val ESPERA_AO_SAIR_MS = 5_000L

/**
 * Menu inicial: observa se há partida em andamento gravada (passo 27), para mostrar
 * "Continuar partida". O Room reemite a cada gravação, então voltar da partida já atualiza o menu.
 * Também oferece os níveis da IA do `balanceamento.json` (passo 33) e os perfis do aparelho, com o
 * que joga agora (passo 53).
 */
@HiltViewModel
class MenuViewModel
    @Inject
    constructor(
        repositorio: RepositorioDePartidas,
        balanceamento: Balanceamento,
        private val perfis: RepositorioDePerfis,
        private val configuracoes: RepositorioDeConfiguracoes,
    ) : ViewModel() {
        /** Se há partida para continuar. */
        val podeContinuar: StateFlow<Boolean> =
            repositorio
                .existeEmAndamento()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = false)

        /** Os níveis da IA, do mais fraco ao mais forte. */
        val niveisIa: List<NivelIa> = balanceamento.niveisIa

        /** Os perfis e o que joga; o ativo que sumiu do banco cai no primeiro. */
        val perfisNoMenu: StateFlow<PerfisNoMenu> =
            combine(perfis.perfis(), configuracoes.configuracoes) { lista, config ->
                val ativo = lista.firstOrNull { it.id == config.perfilAtivo } ?: lista.firstOrNull()
                PerfisNoMenu(lista, ativo?.id ?: 0)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = PerfisNoMenu())

        /** O "Girar o tabuleiro" gravado (passo 55): o menu abre com ele. */
        val girarTabuleiro: StateFlow<Boolean> =
            configuracoes.configuracoes
                .map { it.girarTabuleiro }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = false)

        /** Grava o "Girar o tabuleiro" escolhido no menu. */
        fun girar(ligado: Boolean) {
            viewModelScope.launch { configuracoes.atualizar { it.copy(girarTabuleiro = ligado) } }
        }

        /** O perfil [id] passa a jogar. */
        fun escolherPerfil(id: Long) {
            viewModelScope.launch { configuracoes.atualizar { it.copy(perfilAtivo = id) } }
        }

        /** Cria um perfil com o [nome] e já o põe para jogar; com 4 perfis, nada acontece. */
        fun criarPerfil(nome: String) {
            viewModelScope.launch {
                val novo = perfis.criar(nome) ?: return@launch
                configuracoes.atualizar { it.copy(perfilAtivo = novo.id) }
            }
        }
    }

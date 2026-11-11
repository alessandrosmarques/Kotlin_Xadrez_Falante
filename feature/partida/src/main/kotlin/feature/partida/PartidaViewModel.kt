package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.DesfazerLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ErroPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaIntent
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PartidaUiState
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.paraUiState
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val CHAVE_LANCES = "lances"
private const val CHAVE_ENCERRAMENTO = "encerramento"

/**
 * Partida em fluxo unidirecional (doc 04): recebe [PartidaIntent], chama os casos de uso do
 * domínio e expõe [uiState]. Não tem regra de xadrez: legalidade, fim e empates vêm do domínio.
 *
 * Os lances (em UCI) e o encerramento ficam no [SavedStateHandle] para a partida sobreviver à
 * rotação e ao processo recriado; a gravação em banco de dados entra no passo 27.
 *
 * Erros esperados (lance ilegal, nada para desfazer) não mudam nada nem mostram mensagem: o
 * jogador nunca é punido por um toque errado (doc 15 §13).
 */
class PartidaViewModel(private val estadoSalvo: SavedStateHandle) : ViewModel() {
    private val jogarLance = JogarLance()
    private val desfazerLance = DesfazerLance()
    private val encerrarPartida = EncerrarPartida()

    private var estado: EstadoPartida = restaurar()
    private val estadoDaTela = MutableStateFlow(estado.paraUiState())

    /** Estado atual da tela. */
    val uiState: StateFlow<PartidaUiState> = estadoDaTela.asStateFlow()

    /** Trata uma ação do jogador. */
    fun processar(intent: PartidaIntent) {
        val resultado =
            when (intent) {
                is PartidaIntent.Jogar -> jogarLance(estado, intent.lance)
                PartidaIntent.Desfazer -> desfazerLance(estado)
                PartidaIntent.Abandonar -> encerrar(Encerramento.Abandonar(estado.posicao.vez))
                PartidaIntent.CombinarEmpate -> encerrar(Encerramento.EmpateCombinado)
                is PartidaIntent.PedirEmpate -> encerrar(Encerramento.Reivindicar(intent.reivindicacao))
                PartidaIntent.NovaPartida -> Resultado.Sucesso(EstadoPartida.doHistorico())
            }
        resultado.valorOuNull()?.let { novo ->
            // Jogar, desfazer ou começar de novo reabre a partida: o encerramento salvo deixa de valer
            if (!novo.acabou) estadoSalvo.remove<String>(CHAVE_ENCERRAMENTO)
            atualizar(novo)
        }
    }

    private fun encerrar(encerramento: Encerramento): Resultado<EstadoPartida, ErroPartida> {
        val resultado = encerrarPartida(estado, encerramento)
        if (resultado is Resultado.Sucesso) estadoSalvo[CHAVE_ENCERRAMENTO] = gravar(encerramento)
        return resultado
    }

    private fun atualizar(novo: EstadoPartida) {
        estado = novo
        estadoSalvo[CHAVE_LANCES] = ArrayList(novo.lances.map { it.uci })
        estadoDaTela.value = novo.paraUiState()
    }

    /** Partida salva (lances em UCI e encerramento), refeita pelos mesmos casos de uso. */
    private fun restaurar(): EstadoPartida {
        val lances = estadoSalvo.get<ArrayList<String>>(CHAVE_LANCES).orEmpty()
        val jogada =
            lances.fold(EstadoPartida.doHistorico()) { atual, uci ->
                jogarLance(atual, uci).valorOuNull()
                    ?: atual
            }
        val encerramento = estadoSalvo.get<String>(CHAVE_ENCERRAMENTO)?.let(::ler) ?: return jogada
        return encerrarPartida(jogada, encerramento).valorOuNull() ?: jogada
    }

    // O encerramento vai para o SavedStateHandle como texto simples ("abandono:BRANCA")
    private fun gravar(encerramento: Encerramento): String =
        when (encerramento) {
            is Encerramento.Abandonar -> "abandono:${encerramento.cor.name}"
            Encerramento.EmpateCombinado -> "acordo"
            is Encerramento.Reivindicar -> "empate:${encerramento.reivindicacao.name}"
        }

    private fun ler(texto: String): Encerramento? {
        val (tipo, valor) = texto.split(':', limit = 2).let { it[0] to it.getOrNull(1) }
        return when (tipo) {
            "abandono" -> valor?.let { Encerramento.Abandonar(Cor.valueOf(it)) }
            "acordo" -> Encerramento.EmpateCombinado
            "empate" -> valor?.let { Encerramento.Reivindicar(Reivindicacao.valueOf(it)) }
            else -> null
        }
    }
}

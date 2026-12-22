package io.github.alessandrosmarques.xadrezbruxo.navegacao

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EscolhaDeCor
import io.github.alessandrosmarques.xadrezbruxo.feature.exercito.TelaExercito
import io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz.ARGUMENTO_PECA
import io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz.TelaVozDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.TelaMenu
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.configuracoes.TelaConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico.TelaHistorico
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_CONTINUAR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_CONTROLE_DE_TEMPO
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_COR_DO_JOGADOR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_GIRAR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_NIVEL_IA
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.TelaPartida
import kotlinx.serialization.Serializable

/** Destino: menu inicial. */
@Serializable
data object RotaMenu

/** Destino: configurações e créditos (passo 55). */
@Serializable
data object RotaConfiguracoes

/** Destino: o exército do perfil que joga (passo 54). */
@Serializable
data object RotaExercito

/**
 * Destino: a voz do jogador numa peça (ADR-012).
 *
 * @property peca o código do personagem ("rei-e1"); o nome é a chave que o `VozDaPecaViewModel` lê
 *   no `SavedStateHandle` ([ARGUMENTO_PECA]): mudar um exige mudar o outro.
 */
@Serializable
data class RotaVozDaPeca(val peca: String)

/** Destino: partidas jogadas e exportação PGN (passo 28). */
@Serializable
data object RotaHistorico

/**
 * Destino: tela da partida. Os nomes das propriedades são as chaves que o `PartidaViewModel` lê no
 * `SavedStateHandle` ([ARGUMENTO_CONTROLE_DE_TEMPO], [ARGUMENTO_GIRAR], [ARGUMENTO_CONTINUAR]):
 * mudar um exige mudar o outro.
 *
 * @property controleDeTempo código do [ControleDeTempo] (texto, para a rota não precisar de NavType próprio).
 * @property continuar abrir a partida em andamento gravada em vez de começar outra (passo 27).
 * @property nivelIa número do nível da IA, ou 0 para 2 jogadores (passo 33, [ARGUMENTO_NIVEL_IA]).
 * @property corDoJogador código da `EscolhaDeCor` contra a IA ([ARGUMENTO_COR_DO_JOGADOR]).
 */
@Serializable
data class RotaPartida(
    val controleDeTempo: String = ControleDeTempo.SEM_RELOGIO.codigo,
    val girarACadaLance: Boolean = false,
    val continuar: Boolean = false,
    val nivelIa: Int = 0,
    val corDoJogador: String = EscolhaDeCor.BRANCAS.codigo,
)

/**
 * Grafo de navegação do app. As features não se conhecem (doc 04): é aqui que uma tela
 * passa para a outra, por callbacks.
 */
@Composable
fun NavegacaoXadrezBruxo(modifier: Modifier = Modifier) {
    val navegador = rememberNavController()
    NavHost(navController = navegador, startDestination = RotaMenu, modifier = modifier) {
        composable<RotaMenu> {
            TelaMenu(
                onNovaPartida = { escolha ->
                    navegador.navigate(
                        RotaPartida(
                            controleDeTempo = escolha.controle.codigo,
                            girarACadaLance = escolha.girar,
                            nivelIa = escolha.nivelIa,
                            corDoJogador = escolha.cor.codigo,
                        ),
                    )
                },
                onContinuar = { navegador.navigate(RotaPartida(continuar = true)) },
                onHistorico = { navegador.navigate(RotaHistorico) },
                onExercito = { navegador.navigate(RotaExercito) },
                onConfiguracoes = { navegador.navigate(RotaConfiguracoes) },
            )
        }
        composable<RotaConfiguracoes> {
            TelaConfiguracoes(onVoltar = { navegador.popBackStack() })
        }
        rotasDoExercito(navegador)
        composable<RotaHistorico> {
            TelaHistorico(onVoltar = { navegador.popBackStack() })
        }
        composable<RotaPartida> {
            TelaPartida(onVoltar = { navegador.popBackStack() })
        }
    }
}

/** O exército e, dele, a voz do jogador em cada peça (ADR-012). */
private fun NavGraphBuilder.rotasDoExercito(navegador: NavHostController) {
    composable<RotaExercito> {
        TelaExercito(
            onVoltar = { navegador.popBackStack() },
            onGravarVoz = { navegador.navigate(RotaVozDaPeca(it.codigo)) },
        )
    }
    composable<RotaVozDaPeca> {
        TelaVozDaPeca(onVoltar = { navegador.popBackStack() })
    }
}

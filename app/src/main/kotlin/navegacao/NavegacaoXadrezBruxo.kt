package io.github.alessandrosmarques.xadrezbruxo.navegacao

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.TelaMenu
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico.TelaHistorico
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_CONTINUAR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_CONTROLE_DE_TEMPO
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_GIRAR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.TelaPartida
import kotlinx.serialization.Serializable

/** Destino: menu inicial. */
@Serializable
data object RotaMenu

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
 */
@Serializable
data class RotaPartida(
    val controleDeTempo: String = ControleDeTempo.SEM_RELOGIO.codigo,
    val girarACadaLance: Boolean = false,
    val continuar: Boolean = false,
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
                onNovaPartida = { controle, girar -> navegador.navigate(RotaPartida(controle.codigo, girar)) },
                onContinuar = { navegador.navigate(RotaPartida(continuar = true)) },
                onHistorico = { navegador.navigate(RotaHistorico) },
            )
        }
        composable<RotaHistorico> {
            TelaHistorico(onVoltar = { navegador.popBackStack() })
        }
        composable<RotaPartida> {
            TelaPartida(onVoltar = { navegador.popBackStack() })
        }
    }
}

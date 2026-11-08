package io.github.alessandrosmarques.xadrezbruxo.navegacao

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.TelaMenu
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.TelaPartida
import kotlinx.serialization.Serializable

/** Destino: menu inicial. */
@Serializable
data object RotaMenu

/** Destino: tela da partida. */
@Serializable
data object RotaPartida

/**
 * Grafo de navegação do app. As features não se conhecem (doc 04): é aqui que uma tela
 * passa para a outra, por callbacks.
 */
@Composable
fun NavegacaoXadrezBruxo(modifier: Modifier = Modifier) {
    val navegador = rememberNavController()
    NavHost(navController = navegador, startDestination = RotaMenu, modifier = modifier) {
        composable<RotaMenu> {
            TelaMenu(onNovaPartida = { navegador.navigate(RotaPartida) })
        }
        composable<RotaPartida> {
            TelaPartida(onVoltar = { navegador.popBackStack() })
        }
    }
}

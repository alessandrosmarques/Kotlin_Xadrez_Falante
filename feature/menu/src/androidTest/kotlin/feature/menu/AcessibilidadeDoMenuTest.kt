package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.Configuracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResumoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.Perfil
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.configuracoes.ConteudoDasConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico.ConteudoDoHistorico
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * As checagens do Accessibility Scanner (Accessibility Test Framework) nas telas do menu (passo 57):
 * alvo de toque, rótulo, contraste e texto cortado. Quebram ao primeiro problema, com a lista do
 * que corrigir. Rodam só no aparelho (no Robolectric as checagens não acontecem):
 * `.\gradlew.bat :feature:menu:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class AcessibilidadeDoMenuTest {
    @get:Rule
    val compose = createComposeRule()

    private val niveis = requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).niveisIa

    private fun checar(tela: @Composable () -> Unit) {
        compose.enableAccessibilityChecks()
        compose.setContent { XadrezBruxoTheme { tela() } }
        compose.onRoot().tryPerformAccessibilityChecks()
    }

    @Test
    fun menu() =
        checar {
            ConteudoDoMenu(
                podeContinuar = true,
                niveisIa = niveis,
                onNovaPartida = {},
                onContinuar = {},
                onHistorico = {},
            )
        }

    @Test
    fun configuracoes() = checar { ConteudoDasConfiguracoes(Configuracoes(), aoMudar = {}, onVoltar = {}) }

    @Test
    fun perfis() =
        checar {
            ConteudoDosPerfis(
                PerfisNoMenu(listOf(Perfil(1L, ""), Perfil(2L, "Ana")), ativo = 1L),
                aoEscolher = {},
                aoCriar = {},
                aoFechar = {},
            )
        }

    @Test
    fun historico() =
        checar {
            ConteudoDoHistorico(
                listOf(
                    ResumoDePartida(
                        1L,
                        0L,
                        ControleDeTempo.SEM_RELOGIO,
                        41,
                        ResultadoPartida.XequeMate(Cor.BRANCA),
                        false,
                    ),
                    ResumoDePartida(2L, 0L, ControleDeTempo.DEZ_MAIS_CINCO, 12, null, true),
                ),
                aoCompartilhar = {},
                aoCompartilharTodas = {},
                onVoltar = {},
            )
        }
}

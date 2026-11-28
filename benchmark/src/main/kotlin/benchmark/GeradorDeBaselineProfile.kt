package io.github.alessandrosmarques.xadrezbruxo.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gera o Baseline Profile do app (passo 58): o caminho mais comum de um jogador, da abertura ao
 * menu, as configurações, uma partida nova e uma abertura com todas as animações. O plugin grava
 * o resultado em `app/src/release/generated/baselineProfiles/`, que é versionado. Comando no doc 09.
 */
@RunWith(AndroidJUnit4::class)
class GeradorDeBaselineProfile {
    @get:Rule
    val regra = BaselineProfileRule()

    /** O caminho do jogador; também entra no perfil de inicialização (o DEX da abertura). */
    @Test
    fun gerar() =
        regra.collect(packageName = PACOTE, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
            desligarRecusasEBaloes()
            abrirPartidaPeloMenu()
            jogar(ABERTURA_COM_ANIMACOES)
        }
}

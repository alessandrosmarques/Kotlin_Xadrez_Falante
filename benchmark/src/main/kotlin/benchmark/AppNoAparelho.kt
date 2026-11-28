package io.github.alessandrosmarques.xadrezbruxo.benchmark

import android.graphics.Rect
import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/** O app medido. */
internal const val PACOTE = "io.github.alessandrosmarques.xadrezbruxo"
internal const val TAG_TABULEIRO = "tabuleiro"
internal const val ESPERA_MS = 5_000L

/** Tempo para a animação do lance terminar (220 ms) antes do próximo toque. */
private const val PAUSA_ENTRE_TOQUES_MS = 350L

// Geometria do tabuleiro (core/ui/.../GeometriaTabuleiro.kt), em casas
private const val MARGEM_LATERAL = 68f / 118f
private const val ESPACO_ACIMA = 0.6f
private const val CASAS = 8
private const val LARGURA_EM_CASAS = CASAS + 2 * MARGEM_LATERAL
private const val MEIA_CASA = 0.5f

/**
 * Lances que passam por todas as animações: seleção (pulinho), deslize, captura com a peça caindo
 * (5.exd5 e 5...Cxd5) e roque com a torre andando junto (6.O-O).
 */
internal val ABERTURA_COM_ANIMACOES =
    listOf(
        "e2e4",
        "e7e5",
        "g1f3",
        "b8c6",
        "f1c4",
        "g8f6",
        "f3g5",
        "d7d5",
        "e4d5",
        "f6d5",
        "e1g1",
    )

/** Começo do botão que pula a primeira partida guiada ("Pular apresentação (1 de 5)"). */
private const val TEXTO_PULAR = "Pular apresentação"

/** A apresentação aparece um instante depois do tabuleiro. */
private const val ESPERA_DA_APRESENTACAO_MS = 1_500L

/**
 * Espera o menu e toca em "Nova partida" (modo 2 jogadores, o padrão), até o tabuleiro aparecer.
 * Pula a primeira partida guiada (passo 52): enquanto ela não for vista ou pulada, volta em toda
 * partida nova e segura o tabuleiro, e o benchmark mediria uma abertura incompleta.
 */
internal fun MacrobenchmarkScope.abrirPartidaPeloMenu() {
    device.wait(Until.hasObject(By.text("Nova partida")), ESPERA_MS)
    device.findObject(By.text("Nova partida")).click()
    device.wait(Until.hasObject(By.res(TAG_TABULEIRO)), ESPERA_MS)
    device.wait(Until.findObject(By.textStartsWith(TEXTO_PULAR)), ESPERA_DA_APRESENTACAO_MS)?.let {
        it.click()
        SystemClock.sleep(PAUSA_ENTRE_TOQUES_MS)
    }
}

/**
 * Desliga nas configurações os balões de fala e as recusas, e volta ao menu. No modo 2 jogadores
 * o exército do perfil tem personalidade: a confiança muda a cada partida (e fica gravada), uma
 * peça pode recusar e um balão engole o toque seguinte. Sem isso, cada repetição jogaria uma
 * abertura diferente e os números não seriam comparáveis.
 */
internal fun MacrobenchmarkScope.desligarRecusasEBaloes() {
    device.wait(Until.hasObject(By.text("Configurações e créditos")), ESPERA_MS)
    device.findObject(By.text("Configurações e créditos")).click()
    for (opcao in listOf("Balões de fala", "Peças podem recusar")) {
        val linha = device.wait(Until.findObject(By.checkable(true).hasDescendant(By.text(opcao))), ESPERA_MS)
        if (requireNotNull(linha) { "opção \"$opcao\" não encontrada" }.isChecked) linha.click()
    }
    device.pressBack()
}

/** Joga os [lances] (UCI, "e2e4") tocando nas casas, como um jogador. */
internal fun MacrobenchmarkScope.jogar(lances: List<String>) {
    val encontrado = device.wait(Until.findObject(By.res(TAG_TABULEIRO)), ESPERA_MS)
    val area = requireNotNull(encontrado) { "tabuleiro não encontrado" }.visibleBounds
    for (lance in lances) {
        tocar(area, lance.take(2))
        tocar(area, lance.drop(2))
    }
}

/** Toca no centro da [casa] ("e2") e espera a animação acabar. */
private fun MacrobenchmarkScope.tocar(
    area: Rect,
    casa: String,
) {
    val lado = area.width() / LARGURA_EM_CASAS
    val coluna = "abcdefgh".indexOf(casa[0])
    val linhaDeCima = CASAS - casa[1].digitToInt()
    val x = area.left + (MARGEM_LATERAL + coluna + MEIA_CASA) * lado
    val y = area.top + (ESPACO_ACIMA + linhaDeCima + MEIA_CASA) * lado
    device.click(x.toInt(), y.toInt())
    SystemClock.sleep(PAUSA_ENTRE_TOQUES_MS)
}

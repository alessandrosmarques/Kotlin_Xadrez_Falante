package io.github.alessandrosmarques.xadrezbruxo.ui.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Paleta do wireframe aprovado (docs/13-identidade-visual.md). Toda cor do app sai daqui:
 * nada de `Color(0xFF...)` solto nas telas (doc 15 §8).
 */
object CoresXadrezBruxo {
    /** Fundo de papel. */
    val Papel = Color(0xFFEEEAE0)

    /** Nanquim: contornos e texto principal. */
    val Tinta = Color(0xFF2A2420)

    /** Azul caneta: destaques, falas e último lance. */
    val AzulCaneta = Color(0xFF2C4A7A)

    /** Superfícies claras: balões, cartões e olhos das peças. */
    val Claro = Color(0xFFFBF8F1)

    /** Superfície neutra: relógios, trilhos de barras e fundos de retrato. */
    val Neutro = Color(0xFFE4DFD3)

    /** Casa clara do tabuleiro. */
    val CasaClara = Color(0xFFF5F2EB)

    /** Casa escura do tabuleiro. */
    val CasaEscura = Color(0xFFA8A49E)

    /** Amarelo de apoio: seleção, XP, estrelas e botão Dica. */
    val Ouro = Color(0xFFD4A63A)

    /** Fundo do botão em destaque (Dica). */
    val OuroClaro = Color(0xFFF3E6BF)

    /** Vermelho de apoio: confiança baixa e captura. */
    val Vermelho = Color(0xFFB9533F)

    /** Verde de apoio: confiança alta (reservado). */
    val Verde = Color(0xFF6E9A5B)
}

/**
 * Esquema do Material 3 montado com a paleta. Só existe o tema claro: o visual do jogo é papel
 * e nanquim, e um tema escuro precisa de arte própria (fica para depois da v1).
 */
internal val EsquemaDeCores: ColorScheme =
    lightColorScheme(
        primary = CoresXadrezBruxo.AzulCaneta,
        onPrimary = CoresXadrezBruxo.Claro,
        secondary = CoresXadrezBruxo.Ouro,
        onSecondary = CoresXadrezBruxo.Tinta,
        secondaryContainer = CoresXadrezBruxo.OuroClaro,
        onSecondaryContainer = CoresXadrezBruxo.Tinta,
        background = CoresXadrezBruxo.Papel,
        onBackground = CoresXadrezBruxo.Tinta,
        surface = CoresXadrezBruxo.Claro,
        onSurface = CoresXadrezBruxo.Tinta,
        surfaceVariant = CoresXadrezBruxo.Neutro,
        onSurfaceVariant = CoresXadrezBruxo.Tinta,
        outline = CoresXadrezBruxo.Tinta,
        error = CoresXadrezBruxo.Vermelho,
        onError = CoresXadrezBruxo.Claro,
    )

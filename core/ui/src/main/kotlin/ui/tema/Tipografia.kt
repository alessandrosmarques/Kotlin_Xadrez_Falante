package io.github.alessandrosmarques.xadrezbruxo.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.alessandrosmarques.xadrezbruxo.ui.R

/**
 * Kalam: títulos, balões e falas. É a fonte mais próxima do traço do wireframe.
 * Licença OFL em `res/raw/licenca_fonte_kalam.txt`.
 */
val FonteKalam =
    FontFamily(
        Font(R.font.kalam_regular, FontWeight.Normal),
        Font(R.font.kalam_bold, FontWeight.Bold),
    )

/**
 * Shantell Sans: botões, números e painéis. Também é manuscrita, mas reta e mais legível
 * em tamanho pequeno. Licença OFL em `res/raw/licenca_fonte_shantell_sans.txt`.
 */
val FonteShantell =
    FontFamily(
        Font(R.font.shantell_sans_regular, FontWeight.Normal),
        Font(R.font.shantell_sans_semibold, FontWeight.SemiBold),
    )

/** Estilo em Kalam com tamanho e entrelinha em sp. */
private fun kalam(
    tamanho: Int,
    entrelinha: Int,
) = TextStyle(fontFamily = FonteKalam, fontSize = tamanho.sp, lineHeight = entrelinha.sp)

/** Estilo em Shantell Sans com tamanho e entrelinha em sp. */
private fun shantell(
    tamanho: Int,
    entrelinha: Int,
    peso: FontWeight = FontWeight.Normal,
) = TextStyle(fontFamily = FonteShantell, fontWeight = peso, fontSize = tamanho.sp, lineHeight = entrelinha.sp)

/** Escala tipográfica do Material 3 com a divisão Kalam (títulos) e Shantell (interface). */
internal val TipografiaXadrezBruxo =
    Typography(
        displayLarge = kalam(tamanho = 56, entrelinha = 64),
        headlineLarge = kalam(tamanho = 36, entrelinha = 44),
        headlineMedium = kalam(tamanho = 30, entrelinha = 38),
        titleLarge = kalam(tamanho = 26, entrelinha = 34),
        titleMedium = shantell(tamanho = 20, entrelinha = 26, peso = FontWeight.SemiBold),
        bodyLarge = shantell(tamanho = 18, entrelinha = 26),
        bodyMedium = shantell(tamanho = 16, entrelinha = 22),
        labelLarge = shantell(tamanho = 18, entrelinha = 24, peso = FontWeight.SemiBold),
        labelMedium = shantell(tamanho = 14, entrelinha = 20),
    )

/** Estilo das falas nos balões: Kalam, legível no tamanho de duas linhas do wireframe. */
val EstiloBalao = kalam(tamanho = 22, entrelinha = 28)

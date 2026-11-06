package io.github.alessandrosmarques.xadrezbruxo.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Medidas do layout. As telas usam estes nomes em vez de números soltos (doc 15 §8). */
object Medidas {
    /** Margem lateral das telas, como no wireframe. */
    val margemTela = 24.dp

    /** Espaço entre blocos de uma tela. */
    val espacoBloco = 32.dp

    /** Espaço entre itens de um mesmo bloco. */
    val espacoItem = 12.dp

    /** Espessura do contorno de nanquim em cartões e botões. */
    val contorno = 3.dp

    /** Raio dos cantos de cartões e botões. */
    val raio = 22.dp

    /** Alvo mínimo de toque (acessibilidade, passo 57). */
    val alvoToque = 48.dp
}

/** Cantos arredondados, como os cartões e balões do wireframe. */
internal val FormasXadrezBruxo =
    Shapes(
        small = RoundedCornerShape(Medidas.raio / 2),
        medium = RoundedCornerShape(Medidas.raio),
        large = RoundedCornerShape(Medidas.raio),
    )

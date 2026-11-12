package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.Medidas
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/**
 * Cartão claro com contorno de nanquim e cantos redondos, o mesmo dos painéis do wireframe.
 * Base dos diálogos e do resultado da partida.
 */
@Composable
fun CartaoXadrezBruxo(
    modifier: Modifier = Modifier,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                .border(Medidas.contorno, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                .padding(Medidas.margemTela),
        verticalArrangement = Arrangement.spacedBy(Medidas.espacoItem),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = conteudo,
    )
}

/**
 * Diálogo no estilo do jogo (cartão do wireframe) em vez do `AlertDialog` do Material: título em
 * Kalam, texto curto e as ações empilhadas, cada uma com alvo de toque de 48 dp.
 *
 * @param aoFechar toque fora do cartão ou botão Voltar.
 * @param acoes os botões, de cima para baixo (o principal primeiro).
 */
@Composable
fun DialogoXadrezBruxo(
    titulo: String,
    aoFechar: () -> Unit,
    texto: String? = null,
    acoes: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = aoFechar) {
        CartaoXadrezBruxo(Modifier.fillMaxWidth()) {
            Text(
                text = titulo,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (texto != null) {
                Text(
                    text = texto,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
            acoes()
        }
    }
}

@Preview
@Composable
private fun PreviaCartao() {
    XadrezBruxoTheme {
        CartaoXadrezBruxo {
            Text("Desistir?", style = MaterialTheme.typography.headlineMedium)
            BotaoXadrezBruxo(texto = "Continuar jogando", onClick = {}, destaque = true)
        }
    }
}

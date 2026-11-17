package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.DialogoXadrezBruxo

/**
 * Confirmação de desistência (RF-05). No modo local qualquer um dos dois pode desistir, não só
 * quem tem a vez, por isso o diálogo pergunta o lado. Contra a IA ([corDoJogador]), só o jogador
 * desiste. "Continuar jogando" vem primeiro e em destaque: desistir sem querer não tem volta
 * (doc 15 §13).
 */
@Composable
fun DialogoDesistir(
    aoDesistir: (Cor) -> Unit,
    aoFechar: () -> Unit,
    corDoJogador: Cor? = null,
) {
    DialogoXadrezBruxo(
        titulo = stringResource(R.string.desistir_titulo),
        texto = stringResource(R.string.desistir_texto),
        aoFechar = aoFechar,
    ) {
        BotaoXadrezBruxo(stringResource(R.string.dialogo_continuar), aoFechar, Modifier.fillMaxWidth(), destaque = true)
        if (corDoJogador != null) {
            BotaoXadrezBruxo(
                stringResource(R.string.desistir_contra_ia),
                { aoDesistir(corDoJogador) },
                Modifier.fillMaxWidth(),
            )
        } else {
            BotaoXadrezBruxo(
                stringResource(R.string.desistir_brancas),
                { aoDesistir(Cor.BRANCA) },
                Modifier.fillMaxWidth(),
            )
            BotaoXadrezBruxo(
                stringResource(R.string.desistir_pretas),
                { aoDesistir(Cor.PRETA) },
                Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Empate no modo local (RF-02, RF-05): quem tem a vez oferece e o outro aceita ali mesmo no
 * aparelho (FIDE 9.1). Se a regra já permite pedir o empate (50 lances ou tripla repetição,
 * FIDE 9.2 e 9.3), o pedido aparece junto e não depende do outro lado.
 *
 * Contra a IA ([contraIa]) não há oferta: o computador não negocia, e o diálogo só mostra o que a
 * regra permite pedir (passo 33).
 *
 * @param quemOferece o lado que tem a vez.
 * @param pedidos empates que podem ser pedidos agora.
 */
@Composable
fun DialogoEmpate(
    quemOferece: Cor,
    pedidos: Set<Reivindicacao>,
    aoAceitar: () -> Unit,
    aoPedir: (Reivindicacao) -> Unit,
    aoFechar: () -> Unit,
    contraIa: Boolean = false,
) {
    if (contraIa) {
        DialogoEmpateContraIa(pedidos, aoPedir, aoFechar)
        return
    }
    val textoDaOferta =
        when (quemOferece) {
            Cor.BRANCA -> R.string.empate_brancas_oferecem
            Cor.PRETA -> R.string.empate_pretas_oferecem
        }
    val oferece = stringResource(textoDaOferta)
    DialogoXadrezBruxo(
        titulo = stringResource(R.string.empate_titulo),
        texto = oferece,
        aoFechar = aoFechar,
    ) {
        BotaoXadrezBruxo(stringResource(R.string.empate_aceitar), aoAceitar, Modifier.fillMaxWidth(), destaque = true)
        BotaoXadrezBruxo(stringResource(R.string.empate_recusar), aoFechar, Modifier.fillMaxWidth())
        if (pedidos.isNotEmpty()) {
            Text(
                text = stringResource(R.string.empate_pedido_texto),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            // Ordem fixa para a tela não mudar de um lance para o outro
            Reivindicacao.entries.filter { it in pedidos }.forEach { pedido ->
                BotaoXadrezBruxo(textoDoPedido(pedido), { aoPedir(pedido) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun DialogoEmpateContraIa(
    pedidos: Set<Reivindicacao>,
    aoPedir: (Reivindicacao) -> Unit,
    aoFechar: () -> Unit,
) {
    DialogoXadrezBruxo(
        titulo = stringResource(R.string.empate_titulo),
        texto = stringResource(R.string.empate_contra_ia_texto),
        aoFechar = aoFechar,
    ) {
        if (pedidos.isEmpty()) {
            Text(
                text = stringResource(R.string.empate_contra_ia_ainda_nao),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
        Reivindicacao.entries.filter { it in pedidos }.forEach { pedido ->
            BotaoXadrezBruxo(textoDoPedido(pedido), { aoPedir(pedido) }, Modifier.fillMaxWidth())
        }
        BotaoXadrezBruxo(stringResource(R.string.dialogo_continuar), aoFechar, Modifier.fillMaxWidth(), destaque = true)
    }
}

@Composable
private fun textoDoPedido(pedido: Reivindicacao): String =
    stringResource(
        when (pedido) {
            Reivindicacao.CINQUENTA_LANCES -> R.string.empate_pedir_50_lances
            Reivindicacao.REPETICAO_TRIPLA -> R.string.empate_pedir_repeticao
        },
    )

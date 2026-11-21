package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alessandrosmarques.xadrezbruxo.ui.R
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro.TemaTabuleiro

/** O nome da skin para o jogador (passo 56), no `strings.xml` (regra 4). */
@Composable
fun nomeDaSkin(skin: SkinPeca): String =
    stringResource(
        when (skin) {
            SkinPeca.CLASSICA -> R.string.skin_classica
            SkinPeca.BRUXARIA -> R.string.skin_bruxaria
        },
    )

/** O nome do tema do tabuleiro para o jogador (passo 56). */
@Composable
fun nomeDoTema(tema: TemaTabuleiro): String =
    stringResource(
        when (tema) {
            TemaTabuleiro.PAPEL -> R.string.tema_papel
            TemaTabuleiro.NOITE -> R.string.tema_noite
        },
    )

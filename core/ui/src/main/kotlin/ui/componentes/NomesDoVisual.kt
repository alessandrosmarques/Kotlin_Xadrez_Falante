package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alessandrosmarques.xadrezbruxo.ui.R
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.SkinPeca

/** O nome da skin para o jogador (passo 56), no `strings.xml` (regra 4). */
@Composable
fun nomeDaSkin(skin: SkinPeca): String =
    stringResource(
        when (skin) {
            SkinPeca.CLASSICA -> R.string.skin_classica
            SkinPeca.BRUXARIA -> R.string.skin_bruxaria
        },
    )

package io.github.alessandrosmarques.xadrezbruxo.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alessandrosmarques.xadrezbruxo.ui.R

/**
 * Nome de um nível da IA para o jogador, pelo id estável do `balanceamento.json` (passo 33). O
 * texto fica no `strings.xml` (regra 4): o arquivo de balanceamento só tem números e ids. Um id
 * sem nome (nível novo, ainda sem tradução) mostra o próprio id.
 */
@Composable
fun nomeDoNivelIa(id: String): String =
    when (id) {
        "aprendiz" -> stringResource(R.string.nivel_ia_aprendiz)
        "iniciado" -> stringResource(R.string.nivel_ia_iniciado)
        "adepto" -> stringResource(R.string.nivel_ia_adepto)
        "feiticeiro" -> stringResource(R.string.nivel_ia_feiticeiro)
        "mago" -> stringResource(R.string.nivel_ia_mago)
        "grao-mago" -> stringResource(R.string.nivel_ia_grao_mago)
        "arquimago" -> stringResource(R.string.nivel_ia_arquimago)
        else -> id
    }

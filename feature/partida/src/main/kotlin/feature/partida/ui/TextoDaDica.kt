package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.AvisoNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.DicaNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.TipoDeAviso

/**
 * A dica em frases do `strings.xml` (regra 4): quem aconselha e o lance, os avisos e, no
 * arquimago, o plano. As falas com sotaque e temperamento chegam com o banco de falas (passo 46).
 */
@Composable
fun textoDaDica(dica: DicaNaTela): String {
    val abertura =
        when {
            dica.lanceSan == null -> stringResource(R.string.partida_dica_sem_lance, dica.quem)
            dica.espontanea -> stringResource(R.string.partida_dica_espontanea, dica.quem, dica.lanceSan)
            else -> stringResource(R.string.partida_dica_lance, dica.quem, dica.lanceSan)
        }
    val avisos = dica.avisos.map { textoDoAviso(it) }
    val plano =
        dica.plano.takeIf { it.size > 1 }?.let {
            stringResource(
                R.string.partida_dica_plano,
                it.joinToString(" "),
            )
        }
    return (listOf(abertura) + avisos + listOfNotNull(plano)).joinToString(" ")
}

/** A frase de cada aviso: contra o exército (`true`) ou a favor (`false`). */
private val FRASES: Map<Pair<TipoDeAviso, Boolean>, Int> =
    mapOf(
        (TipoDeAviso.PECA_AMEACADA to true) to R.string.aviso_peca_ameacada,
        (TipoDeAviso.PECA_PENDURADA to true) to R.string.aviso_peca_ameacada,
        (TipoDeAviso.PECA_PENDURADA to false) to R.string.aviso_favor_peca_pendurada,
        (TipoDeAviso.GARFO to true) to R.string.aviso_contra_garfo,
        (TipoDeAviso.GARFO to false) to R.string.aviso_favor_garfo,
        (TipoDeAviso.CRAVADA to true) to R.string.aviso_contra_cravada,
        (TipoDeAviso.CRAVADA to false) to R.string.aviso_favor_cravada,
        (TipoDeAviso.AMEACA_DE_MATE to true) to R.string.aviso_contra_ameaca_de_mate,
        (TipoDeAviso.AMEACA_DE_MATE to false) to R.string.aviso_favor_ameaca_de_mate,
        (TipoDeAviso.ATAQUE_DESCOBERTO to true) to R.string.aviso_contra_ataque_descoberto,
        (TipoDeAviso.ATAQUE_DESCOBERTO to false) to R.string.aviso_favor_ataque_descoberto,
    )

// A peça ameaçada é sempre contra nós; um aviso sem frase a favor usa a de contra
@Composable
private fun textoDoAviso(aviso: AvisoNaTela): String =
    stringResource(FRASES[aviso.tipo to aviso.contra] ?: FRASES.getValue(aviso.tipo to true), aviso.casa)

package io.github.alessandrosmarques.xadrezbruxo.feature.partida.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.R
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/**
 * Frase curta com o fim da partida, para a faixa sob o tabuleiro. O resultado completo fica no
 * `CartaoDeResultado`.
 */
@Composable
fun textoDoResultado(resultado: ResultadoPartida): String =
    when (resultado) {
        is ResultadoPartida.XequeMate -> stringResource(R.string.partida_fim_mate, lado(resultado.vencedor))
        is ResultadoPartida.Abandono -> stringResource(R.string.partida_fim_abandono, lado(resultado.vencedor))
        is ResultadoPartida.TempoEsgotado -> stringResource(R.string.partida_fim_tempo, lado(resultado.vencedor))
        is ResultadoPartida.Empate -> stringResource(textoDoEmpate(resultado.motivo))
    }

@Composable
private fun lado(cor: Cor): String =
    stringResource(if (cor == Cor.BRANCA) R.string.partida_lado_brancas else R.string.partida_lado_pretas)

private fun textoDoEmpate(motivo: MotivoEmpate): Int =
    when (motivo) {
        MotivoEmpate.AFOGAMENTO -> R.string.partida_empate_afogamento
        MotivoEmpate.MATERIAL_INSUFICIENTE -> R.string.partida_empate_material
        MotivoEmpate.SETENTA_E_CINCO_LANCES -> R.string.partida_empate_75_lances
        MotivoEmpate.REPETICAO_QUINTUPLA -> R.string.partida_empate_quintupla
        MotivoEmpate.CINQUENTA_LANCES -> R.string.partida_empate_50_lances
        MotivoEmpate.REPETICAO_TRIPLA -> R.string.partida_empate_tripla
        MotivoEmpate.ACORDO -> R.string.partida_empate_acordo
        MotivoEmpate.TEMPO_SEM_MATERIAL -> R.string.partida_empate_tempo
    }

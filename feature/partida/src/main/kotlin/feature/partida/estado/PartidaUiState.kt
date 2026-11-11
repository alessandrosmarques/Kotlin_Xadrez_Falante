package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao

/**
 * O que a tela da partida mostra (fluxo unidirecional, doc 04): só leitura, montado pelo
 * [io.github.alessandrosmarques.xadrezbruxo.feature.partida.PartidaViewModel] a partir do
 * [EstadoPartida]. Nenhuma regra é calculada aqui; os valores vêm prontos do domínio.
 *
 * @property empatesDisponiveis empates que quem joga pode pedir agora (50 lances, tripla repetição).
 */
data class PartidaUiState(
    val posicao: Posicao,
    val ultimoLance: Lance?,
    val vez: Cor,
    val emXeque: Boolean,
    val resultado: ResultadoPartida?,
    val podeDesfazer: Boolean,
    val empatesDisponiveis: Set<Reivindicacao>,
)

/** Estado de tela do [EstadoPartida]. */
internal fun EstadoPartida.paraUiState(): PartidaUiState =
    PartidaUiState(
        posicao = posicao,
        ultimoLance = ultimoLance,
        vez = posicao.vez,
        emXeque = emXeque,
        resultado = resultado,
        podeDesfazer = lances.isNotEmpty(),
        empatesDisponiveis = if (acabou) emptySet() else situacao.reivindicacoes,
    )

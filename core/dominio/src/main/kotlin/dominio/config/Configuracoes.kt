package io.github.alessandrosmarques.xadrezbruxo.dominio.config

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import kotlinx.coroutines.flow.Flow

/**
 * As configurações do jogador (doc 08), guardadas no aparelho.
 *
 * @property guiaVisto a primeira partida guiada já foi vista ou pulada (passo 52).
 * @property perfilAtivo o perfil que joga agora (passo 53).
 * @property baloesDeFala mostrar os balões de fala das peças; desligado, elas ficam caladas (a
 *   recusa e a dica continuam na faixa sob o tabuleiro).
 * @property frequenciaDeFalas quanto as peças falam (RF-34, passo 55).
 * @property audioDasFalas tocar o áudio das falas que têm áudio (ADR-007); desligado por padrão.
 * @property recusasLigadas as peças podem recusar; desligado, só reclamam (Q3, acessibilidade).
 * @property girarTabuleiro girar o tabuleiro a cada lance no modo 2 jogadores (RF-12).
 * @property reduzirAnimacoes sem deslize, queda nem pulinho das peças (doc 13).
 */
data class Configuracoes(
    val guiaVisto: Boolean = false,
    val perfilAtivo: Long = PERFIL_PADRAO,
    val baloesDeFala: Boolean = true,
    val frequenciaDeFalas: FrequenciaDeFalas = FrequenciaDeFalas.NORMAL,
    val audioDasFalas: Boolean = false,
    val recusasLigadas: Boolean = true,
    val girarTabuleiro: Boolean = false,
    val reduzirAnimacoes: Boolean = false,
)

/** Onde as configurações ficam (DataStore no `:core:dados`). */
interface RepositorioDeConfiguracoes {
    /** As configurações atuais, e de novo a cada mudança. */
    val configuracoes: Flow<Configuracoes>

    /** Muda as configurações de uma vez (a [mudanca] recebe as atuais). */
    suspend fun atualizar(mudanca: (Configuracoes) -> Configuracoes)
}

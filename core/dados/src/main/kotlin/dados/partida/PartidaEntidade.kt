package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Linha da tabela `partida` (doc 08). A posição não é gravada: é refeita dos lances (RNF-12).
 *
 * As colunas de perfil já existem, vazias, para o passo 38 não precisar de migração só para criá-las.
 *
 * @property modo `LOCAL` (2 jogadores) ou `IA` (passo 33).
 * @property nivelIa número do nível da IA (1 a 7), só no modo `IA`.
 * @property corIa cor do computador, `brancas` ou `pretas`, só no modo `IA` (versão 3 do banco).
 * @property lancesUci lances em UCI separados por espaço (`e2e4 e7e5`).
 * @property resultado placar do PGN (`1-0`, `0-1`, `1/2-1/2`), ou `null` sem fim.
 * @property motivoFim código estável do `ResultadoPartida`, ou `null` sem fim.
 * @property controleTempo código estável do `ControleDeTempo` (`TimeControl` do PGN: `600+5`, `-`).
 * @property iniciadaEm e [encerradaEm] em milissegundos desde 1970 (hora do aparelho).
 * @property emAndamento no máximo uma partida tem 1 (doc 08); a anterior passa a 0 ao começar outra.
 */
@Entity(tableName = "partida", indices = [Index("emAndamento")])
data class PartidaEntidade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modo: String,
    val perfilBrancasId: Long? = null,
    val perfilPretasId: Long? = null,
    val nivelIa: Int? = null,
    val corIa: String? = null,
    val semente: Long,
    val fenInicial: String,
    val lancesUci: String,
    val resultado: String?,
    val motivoFim: String?,
    val controleTempo: String,
    val girarTabuleiro: Boolean,
    val tempoBrancasMs: Long?,
    val tempoPretasMs: Long?,
    val iniciadaEm: Long,
    val encerradaEm: Long?,
    val emAndamento: Boolean,
    val personalidade: String? = null,
)

package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import androidx.room.Entity

/**
 * Perfil do único exército até os perfis chegarem (passo 53). A coluna já existe para a migração
 * dos perfis só preencher os outros.
 */
const val PERFIL_PADRAO = 1L

/**
 * Um personagem do exército guardado entre partidas (passo 42, doc 08): a confiança e o XP
 * consolidados, atualizados na mesma transação de cada lance. Nome, sotaque e temperamento vêm
 * dos catálogos pelo [idPeca] (`rei-e1`); renomear e skin entram com a tela do exército (passo 54).
 */
@Entity(tableName = "personagem", primaryKeys = ["perfilId", "idPeca"])
data class PersonagemEntidade(
    val perfilId: Long,
    val idPeca: String,
    val confianca: Int,
    val xp: Int,
)

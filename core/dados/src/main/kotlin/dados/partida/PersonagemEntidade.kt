package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import androidx.room.Entity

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

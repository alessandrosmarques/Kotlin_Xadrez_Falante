package io.github.alessandrosmarques.xadrezbruxo.dados.perfil

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.MAXIMO_DE_PERFIS
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.Perfil
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.RepositorioDePerfis
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.nomeDePerfil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Um perfil do aparelho (passo 53, doc 08). O perfil 1 vem da migração 4 → 5, sem nome, e fica com
 * o exército de antes dos perfis.
 */
@Entity(tableName = "perfil")
data class PerfilEntidade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
)

/** Acesso aos perfis. */
@Dao
interface PerfilDao {
    /** Os perfis, do mais antigo para o mais novo. */
    @Query("SELECT * FROM perfil ORDER BY id")
    fun perfis(): Flow<List<PerfilEntidade>>

    /** Quantos perfis há. */
    @Query("SELECT COUNT(*) FROM perfil")
    suspend fun quantos(): Int

    /** Grava o [perfil] e devolve o id. */
    @Insert
    suspend fun inserir(perfil: PerfilEntidade): Long

    /** Cria o perfil se ainda cabe; contar e inserir na mesma transação não deixa passar de [maximo]. */
    @Transaction
    suspend fun criarSeCouber(
        perfil: PerfilEntidade,
        maximo: Int,
    ): Long? = if (quantos() >= maximo) null else inserir(perfil)
}

/** [RepositorioDePerfis] com Room. */
class RepositorioDePerfisRoom
    @Inject
    constructor(private val dao: PerfilDao) : RepositorioDePerfis {
        override fun perfis(): Flow<List<Perfil>> = dao.perfis().map { linhas -> linhas.map { Perfil(it.id, it.nome) } }

        override suspend fun criar(nome: String): Perfil? {
            val limpo = nomeDePerfil(nome)
            val id = dao.criarSeCouber(PerfilEntidade(nome = limpo), MAXIMO_DE_PERFIS) ?: return null
            return Perfil(id, limpo)
        }
    }

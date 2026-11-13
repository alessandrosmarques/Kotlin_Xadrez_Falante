package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Acesso à tabela `partida`. */
@Dao
interface PartidaDao {
    /** Grava uma partida nova e devolve o id. */
    @Insert
    suspend fun inserir(partida: PartidaEntidade): Long

    /** Marca como interrompida a partida que estava em andamento. */
    @Query("UPDATE partida SET emAndamento = 0 WHERE emAndamento = 1")
    suspend fun interromperEmAndamento()

    /**
     * Começa uma partida: interrompe a anterior e grava a nova na mesma transação, para nunca
     * existirem duas em andamento (doc 08).
     */
    @Transaction
    suspend fun iniciar(partida: PartidaEntidade): Long {
        interromperEmAndamento()
        return inserir(partida)
    }

    /**
     * Grava o estado depois de um lance, pausa ou fim, numa única instrução (atômica). A hora do
     * fim é guardada na primeira vez e apagada se o fim for desfeito.
     */
    @Query(
        """
        UPDATE partida SET
            lancesUci = :lancesUci,
            resultado = :resultado,
            motivoFim = :motivoFim,
            tempoBrancasMs = :tempoBrancasMs,
            tempoPretasMs = :tempoPretasMs,
            emAndamento = (:resultado IS NULL),
            encerradaEm = CASE WHEN :resultado IS NULL THEN NULL ELSE COALESCE(encerradaEm, :agora) END
        WHERE id = :id
        """,
    )
    @Suppress("LongParameterList") // Uma coluna por parâmetro: é o formato do @Query do Room
    suspend fun atualizar(
        id: Long,
        lancesUci: String,
        resultado: String?,
        motivoFim: String?,
        tempoBrancasMs: Long?,
        tempoPretasMs: Long?,
        agora: Long,
    )

    /** A partida de id [id]. */
    @Query("SELECT * FROM partida WHERE id = :id")
    suspend fun buscar(id: Long): PartidaEntidade?

    /** A partida em andamento mais recente. */
    @Query("SELECT * FROM partida WHERE emAndamento = 1 ORDER BY id DESC LIMIT 1")
    suspend fun emAndamento(): PartidaEntidade?

    /** Todas as partidas, da mais recente para a mais antiga; reemite a cada mudança. */
    @Query("SELECT * FROM partida ORDER BY iniciadaEm DESC, id DESC")
    fun listar(): Flow<List<PartidaEntidade>>

    /** Se há partida em andamento; o Room reemite a cada mudança na tabela. */
    @Query("SELECT EXISTS(SELECT 1 FROM partida WHERE emAndamento = 1)")
    fun existeEmAndamento(): Flow<Boolean>
}

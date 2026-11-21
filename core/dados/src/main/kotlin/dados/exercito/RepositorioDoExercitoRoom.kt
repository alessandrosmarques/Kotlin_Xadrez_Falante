package io.github.alessandrosmarques.xadrezbruxo.dados.exercito

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Upsert
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.PartidaEntidade
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.paraDominio
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.RepositorioDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.apelidoLimpo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.desfechoPara
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** O apelido que o perfil deu a um personagem (passo 54, RF-42). Sem linha, vale o nome do elenco. */
@Entity(tableName = "apelido", primaryKeys = ["perfilId", "idPeca"])
data class ApelidoEntidade(
    val perfilId: Long,
    val idPeca: String,
    val nome: String,
)

/** Acesso aos apelidos, ao reinício do exército e às partidas que contam no histórico. */
@Dao
interface ExercitoDao {
    /** Os apelidos do [perfilId]. */
    @Query("SELECT * FROM apelido WHERE perfilId = :perfilId")
    fun apelidos(perfilId: Long): Flow<List<ApelidoEntidade>>

    /** Grava o apelido, por cima do que houver. */
    @Upsert
    suspend fun guardarApelido(apelido: ApelidoEntidade)

    /** Tira o apelido: o personagem volta ao nome do elenco. */
    @Query("DELETE FROM apelido WHERE perfilId = :perfilId AND idPeca = :idPeca")
    suspend fun apagarApelido(
        perfilId: Long,
        idPeca: String,
    )

    /** Apaga a confiança e o XP guardados do [perfilId]: a próxima partida começa do zero. */
    @Query("DELETE FROM personagem WHERE perfilId = :perfilId")
    suspend fun apagarExercito(perfilId: Long)

    /** As partidas contra a IA que terminaram. */
    @Query("SELECT * FROM partida WHERE modo = 'IA' AND motivoFim IS NOT NULL")
    suspend fun encerradasContraIa(): List<PartidaEntidade>
}

/** [RepositorioDoExercito] com Room. */
class RepositorioDoExercitoRoom
    @Inject
    constructor(private val dao: ExercitoDao) : RepositorioDoExercito {
        override fun apelidos(perfilId: Long): Flow<Map<IdPersonagem, String>> =
            dao.apelidos(perfilId).map { linhas ->
                linhas.mapNotNull { linha -> IdPersonagem.doCodigo(linha.idPeca)?.let { it to linha.nome } }.toMap()
            }

        override suspend fun renomear(
            perfilId: Long,
            id: IdPersonagem,
            nome: String,
        ) {
            val limpo = apelidoLimpo(nome)
            if (limpo.isEmpty()) {
                dao.apagarApelido(perfilId, id.codigo)
            } else {
                dao.guardarApelido(ApelidoEntidade(perfilId, id.codigo, limpo))
            }
        }

        override suspend fun reiniciar(perfilId: Long) = dao.apagarExercito(perfilId)

        override suspend fun historico(perfilId: Long): HistoricoDoExercito {
            val desfechos =
                dao.encerradasContraIa().mapNotNull { linha ->
                    val partida = linha.paraDominio()
                    val ia = partida.modo as? ModoDePartida.ContraIa
                    val resultado = partida.resultado
                    if (ia == null || resultado == null || partida.perfilId != perfilId) return@mapNotNull null
                    resultado.desfechoPara(ia.corDoJogador)
                }
            return HistoricoDoExercito(
                vitorias = desfechos.count { it == Desfecho.VITORIA },
                empates = desfechos.count { it == Desfecho.EMPATE },
                derrotas = desfechos.count { it == Desfecho.DERROTA || it == Desfecho.ABANDONO },
            )
        }
    }

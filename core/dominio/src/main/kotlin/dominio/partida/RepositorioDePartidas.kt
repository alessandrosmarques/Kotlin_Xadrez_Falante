package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeDaPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import kotlinx.coroutines.flow.Flow

/**
 * Partida como fica gravada no aparelho (RF-07, doc 08): o suficiente para refazer o estado
 * exatamente como estava. A posição não é gravada, é refeita dos lances (doc 04, RNF-12).
 *
 * @property id identificador no banco; 0 antes de gravar.
 * @property modo dois jogadores ou contra a IA, com o nível e a cor do computador (passo 33).
 * @property fenInicial posição de partida em FEN.
 * @property lances lances em UCI (`e2e4`, `e7e8q`), na ordem.
 * @property resultado como acabou, ou `null` se continua.
 * @property tempoBrancasMs tempo restante das brancas, ou `null` sem relógio.
 * @property tempoPretasMs idem para as pretas.
 * @property personalidade os exércitos com personalidade e os registros da partida (passo 42), ou
 *   `null` numa partida gravada antes dele (abre com uma personalidade nova).
 * @property perfilId o perfil de quem joga contra a IA (passo 53): o exército guardado é o dele.
 */
data class PartidaSalva(
    val id: Long = 0,
    val controle: ControleDeTempo,
    val girar: Boolean,
    val semente: Long,
    val fenInicial: String,
    val lances: List<String> = emptyList(),
    val resultado: ResultadoPartida? = null,
    val tempoBrancasMs: Long? = null,
    val tempoPretasMs: Long? = null,
    val modo: ModoDePartida = ModoDePartida.DoisJogadores,
    val personalidade: PersonalidadeDaPartida? = null,
    val perfilId: Long = PERFIL_PADRAO,
)

/**
 * Linha do histórico de partidas (passo 28): o que a lista mostra, sem os lances.
 *
 * @property iniciadaEm milissegundos desde 1970 (hora do aparelho).
 * @property meiosLances lances jogados, contando os dois lados separadamente.
 * @property emAndamento ainda pode ser continuada; sem resultado e não em andamento = interrompida.
 */
data class ResumoDePartida(
    val id: Long,
    val iniciadaEm: Long,
    val controle: ControleDeTempo,
    val meiosLances: Int,
    val resultado: ResultadoPartida?,
    val emAndamento: Boolean,
)

/**
 * Onde as partidas ficam guardadas. O domínio só conhece esta interface; a implementação com Room
 * fica em `:core:dados` (doc 04).
 */
interface RepositorioDePartidas {
    /**
     * Grava uma partida nova e devolve o id. Na mesma transação, a partida que estava em andamento
     * (se houver) passa a interrompida: há no máximo uma em andamento (doc 08).
     */
    suspend fun iniciar(partida: PartidaSalva): Long

    /**
     * Grava o estado atual da partida [partida] (lances, tempo, resultado, personalidade) e, se
     * vier, o [exercito] guardado entre partidas, **na mesma transação** (passo 42, RNF-10): matar
     * o app no meio não deixa a partida e o exército desencontrados. O exército é o do perfil da
     * partida (passo 53).
     */
    suspend fun salvar(
        partida: PartidaSalva,
        exercito: ExercitoSalvo? = null,
    )

    /** O exército guardado do [perfilId] (passo 53), ou `null` se ele ainda não tem um. */
    suspend fun exercito(perfilId: Long = PERFIL_PADRAO): ExercitoSalvo?

    /** A partida de id [id], ou `null` se não existe. */
    suspend fun buscar(id: Long): PartidaSalva?

    /** A partida em andamento (sem resultado e não interrompida), se houver. */
    suspend fun emAndamento(): PartidaSalva?

    /** Se há partida em andamento, atualizado a cada gravação (o menu mostra "Continuar"). */
    fun existeEmAndamento(): Flow<Boolean>

    /** Todas as partidas, da mais recente para a mais antiga, atualizado a cada gravação. */
    fun listar(): Flow<List<ResumoDePartida>>
}

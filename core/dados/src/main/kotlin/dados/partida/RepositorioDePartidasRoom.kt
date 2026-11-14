package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResumoDePartida
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Modo gravado das partidas de 2 jogadores no mesmo aparelho. */
private const val MODO_LOCAL = "LOCAL"

/**
 * [RepositorioDePartidas] com Room. Converte a [PartidaSalva] do domínio na linha da tabela e de
 * volta; a hora de início e de fim vem de [agora] (hora do aparelho, trocada nos testes).
 */
class RepositorioDePartidasRoom(
    private val dao: PartidaDao,
    private val agora: () -> Long,
) : RepositorioDePartidas {
    /** Construtor usado pelo Hilt, com a hora do sistema. */
    @Inject
    constructor(dao: PartidaDao) : this(dao, System::currentTimeMillis)

    override suspend fun iniciar(partida: PartidaSalva): Long =
        dao.iniciar(
            PartidaEntidade(
                modo = MODO_LOCAL,
                semente = partida.semente,
                fenInicial = partida.fenInicial,
                lancesUci = partida.lances.joinToString(" "),
                resultado = partida.resultado?.notacaoPgn,
                motivoFim = partida.resultado?.codigo,
                controleTempo = partida.controle.codigo,
                girarTabuleiro = partida.girar,
                tempoBrancasMs = partida.tempoBrancasMs,
                tempoPretasMs = partida.tempoPretasMs,
                iniciadaEm = agora(),
                encerradaEm = null,
                emAndamento = partida.resultado == null,
            ),
        )

    override suspend fun salvar(partida: PartidaSalva) {
        dao.atualizar(
            id = partida.id,
            lancesUci = partida.lances.joinToString(" "),
            resultado = partida.resultado?.notacaoPgn,
            motivoFim = partida.resultado?.codigo,
            tempoBrancasMs = partida.tempoBrancasMs,
            tempoPretasMs = partida.tempoPretasMs,
            agora = agora(),
        )
    }

    override suspend fun buscar(id: Long): PartidaSalva? = dao.buscar(id)?.paraDominio()

    override suspend fun emAndamento(): PartidaSalva? = dao.emAndamento()?.paraDominio()

    override fun existeEmAndamento(): Flow<Boolean> = dao.existeEmAndamento()

    override fun listar(): Flow<List<ResumoDePartida>> = dao.listar().map { linhas -> linhas.map { it.paraResumo() } }
}

/** Linha da tabela como [ResumoDePartida]. */
internal fun PartidaEntidade.paraResumo(): ResumoDePartida =
    ResumoDePartida(
        id = id,
        iniciadaEm = iniciadaEm,
        controle = ControleDeTempo.doCodigo(controleTempo),
        meiosLances = lancesUci.split(' ').count { it.isNotEmpty() },
        resultado = motivoFim?.let(ResultadoPartida::doCodigo),
        emAndamento = emAndamento,
    )

/** Linha da tabela como [PartidaSalva]. */
internal fun PartidaEntidade.paraDominio(): PartidaSalva =
    PartidaSalva(
        id = id,
        controle = ControleDeTempo.doCodigo(controleTempo),
        girar = girarTabuleiro,
        semente = semente,
        fenInicial = fenInicial,
        lances = lancesUci.split(' ').filter { it.isNotEmpty() },
        resultado = motivoFim?.let(ResultadoPartida::doCodigo),
        tempoBrancasMs = tempoBrancasMs,
        tempoPretasMs = tempoPretasMs,
    )

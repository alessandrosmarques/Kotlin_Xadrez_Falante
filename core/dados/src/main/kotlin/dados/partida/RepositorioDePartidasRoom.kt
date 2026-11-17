package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResumoDePartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Modo gravado das partidas de 2 jogadores no mesmo aparelho. */
private const val MODO_LOCAL = "LOCAL"

/** Modo gravado das partidas contra o computador (passo 33). */
private const val MODO_IA = "IA"

/** Códigos estáveis da cor do computador na coluna `corIa` (não o nome da constante, doc 08). */
private const val COR_BRANCAS = "brancas"
private const val COR_PRETAS = "pretas"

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
                modo = if (partida.modo is ModoDePartida.ContraIa) MODO_IA else MODO_LOCAL,
                nivelIa = (partida.modo as? ModoDePartida.ContraIa)?.nivel,
                corIa = (partida.modo as? ModoDePartida.ContraIa)?.corDaIa?.let(::codigoDaCor),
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
        modo = modoDePartida(),
    )

/**
 * O modo gravado. Linha do modo `IA` sem nível ou sem cor válidos (banco restaurado de outra
 * versão, corrompido) volta como partida de 2 jogadores: a partida abre, só sem o computador.
 */
internal fun PartidaEntidade.modoDePartida(): ModoDePartida {
    val nivel = nivelIa?.takeIf { it > 0 }
    val cor =
        when (corIa) {
            COR_BRANCAS -> Cor.BRANCA
            COR_PRETAS -> Cor.PRETA
            else -> null
        }
    return if (modo == MODO_IA && nivel != null &&
        cor != null
    ) {
        ModoDePartida.ContraIa(nivel, cor)
    } else {
        ModoDePartida.DoisJogadores
    }
}

private fun codigoDaCor(cor: Cor): String =
    when (cor) {
        Cor.BRANCA -> COR_BRANCAS
        Cor.PRETA -> COR_PRETAS
    }

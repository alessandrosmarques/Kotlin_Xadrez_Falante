package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResumoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.PERFIL_PADRAO
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.FormatoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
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
                // O perfil do jogador fica na coluna da cor dele (passo 53); o computador não tem perfil
                perfilBrancasId = partida.perfilId.takeIf { corDoJogador(partida) == Cor.BRANCA },
                perfilPretasId = partida.perfilId.takeIf { corDoJogador(partida) == Cor.PRETA },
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
                personalidade = partida.personalidade?.let(FormatoDaPersonalidade::escrever),
            ),
        )

    override suspend fun salvar(
        partida: PartidaSalva,
        exercito: ExercitoSalvo?,
    ) {
        dao.salvarComExercito(
            id = partida.id,
            lancesUci = partida.lances.joinToString(" "),
            resultado = partida.resultado?.notacaoPgn,
            motivoFim = partida.resultado?.codigo,
            tempoBrancasMs = partida.tempoBrancasMs,
            tempoPretasMs = partida.tempoPretasMs,
            personalidade = partida.personalidade?.let(FormatoDaPersonalidade::escrever),
            agora = agora(),
            personagens = exercito?.paraLinhas(partida.perfilId).orEmpty(),
        )
    }

    override suspend fun exercito(perfilId: Long): ExercitoSalvo? = dao.personagens(perfilId).paraExercito()

    override suspend fun buscar(id: Long): PartidaSalva? = dao.buscar(id)?.paraDominio()

    override suspend fun emAndamento(): PartidaSalva? = dao.emAndamento()?.paraDominio()

    override fun existeEmAndamento(): Flow<Boolean> = dao.existeEmAndamento()

    override fun listar(): Flow<List<ResumoDePartida>> = dao.listar().map { linhas -> linhas.map { it.paraResumo() } }
}

/** O exército como linhas da tabela `personagem`, no [perfilId]. */
internal fun ExercitoSalvo.paraLinhas(perfilId: Long): List<PersonagemEntidade> =
    IdPersonagem.TODOS.map { PersonagemEntidade(perfilId, it.codigo, confianca.de(it), xp.de(it)) }

/** A cor de quem joga contra a IA; no modo local não há um jogador só. */
private fun corDoJogador(partida: PartidaSalva): Cor? = (partida.modo as? ModoDePartida.ContraIa)?.corDoJogador

/**
 * As linhas como exército, ou `null` se não há um completo (nenhum ainda, ou banco restaurado com
 * personagem faltando ou desconhecido): o jogo começa um exército novo em vez de travar.
 */
internal fun List<PersonagemEntidade>.paraExercito(): ExercitoSalvo? {
    val porPersonagem = mapNotNull { linha -> IdPersonagem.doCodigo(linha.idPeca)?.let { it to linha } }.toMap()
    if (porPersonagem.keys != IdPersonagem.TODOS.toSet()) return null
    return ExercitoSalvo(
        ConfiancaDoExercito(porPersonagem.mapValues { it.value.confianca }),
        XpDoExercito(porPersonagem.mapValues { it.value.xp.coerceAtLeast(0) }),
    )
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
        personalidade = personalidade?.let(FormatoDaPersonalidade::ler),
        // Partida de antes dos perfis, ou do modo local: o perfil padrão
        perfilId = perfilBrancasId ?: perfilPretasId ?: PERFIL_PADRAO,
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

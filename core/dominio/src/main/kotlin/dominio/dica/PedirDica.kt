package io.github.alessandrosmarques.xadrezbruxo.dominio.dica

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.FalhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.PecaEmJogo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Conselheiro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Dica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.LinhaDoMotor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.PedidoDeDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.Identidades
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa

/**
 * O motor que responde às dicas (doc 07 §5): `go depth <d> searchmoves <lances>`, com `MultiPV`.
 * Implementado no `:core:motor`, no processo da análise (ADR-011); nos testes, `MotorDeDicasFalso`.
 */
interface MotorDeDicas {
    /** As linhas do motor para o [pedido] na posição atual do [estado], a melhor primeiro. */
    suspend fun analisar(
        estado: EstadoPartida,
        pedido: PedidoDeDica,
    ): Resultado<List<LinhaDoMotor>, FalhaDoMotor>
}

/** Por que não houve dica. */
sealed interface ErroDaDica {
    /** Na casa não há peça do exército de quem joga com identidade (casa vazia ou peça do adversário). */
    data object SemPeca : ErroDaDica

    /** A partida acabou. */
    data object PartidaEncerrada : ErroDaDica
}

/**
 * A dica de uma peça do exército de quem joga (passo 41, RF-30, RF-31): o nível de sabedoria dela
 * decide o que o motor procura e o que a dica diz ([Conselheiro]).
 *
 * Sem peça escolhida, quem aconselha é a peça viva mais sábia; no empate, a de maior confiança, e
 * depois a ordem do elenco (decidido em 19/11/2026).
 *
 * Se o motor falhar ou não responder, a dica sai sem lance, só com os alertas: o jogador nunca
 * fica sem resposta por causa do motor (doc 15 §6).
 */
class PedirDica(
    private val motor: MotorDeDicas,
    private val balanceamento: BalanceamentoDaPersonalidade,
    private val catalogos: Catalogos,
) {
    private val conselheiro = Conselheiro(balanceamento.confianca.dicaEspontanea)
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)

    /**
     * A dica da peça na [origem] (ou da mais sábia, se `null`), com o XP e a confiança do
     * exército de quem joga.
     */
    suspend operator fun invoke(
        estado: EstadoPartida,
        origem: Casa?,
        xp: XpDoExercito,
        confianca: ConfiancaDoExercito,
    ): Resultado<Dica, ErroDaDica> {
        if (estado.acabou) return Resultado.Falha(ErroDaDica.PartidaEncerrada)
        val vivas = vivasDeQuemJoga(estado)
        val escolhida =
            if (origem != null) {
                vivas.entries.firstOrNull { it.value.casa == origem }?.key
            } else {
                maisSabia(vivas.keys, xp, confianca)
            } ?: return Resultado.Falha(ErroDaDica.SemPeca)
        val casa = vivas.getValue(escolhida).casa
        val nivel = balanceamento.sabedoria.nivelPara(xp.de(escolhida))
        val linhas =
            conselheiro
                .pedido(nivel, estado.posicao, casa)
                ?.let { pedido ->
                    motor.analisar(estado, pedido).valorOuNull()
                }.orEmpty()
        return Resultado.Sucesso(conselheiro.montar(estado.posicao, escolhida, casa, nivel, linhas))
    }

    /**
     * Se a peça na [origem], tocada agora, oferece uma dica sem o jogador pedir (RF-30), pela
     * faixa da confiança efetiva. Determinístico por peça e por lance.
     */
    fun ofereceSozinha(
        estado: EstadoPartida,
        origem: Casa,
        confianca: ConfiancaDoExercito,
    ): Boolean {
        val vivas = if (estado.acabou) emptyMap() else vivasDeQuemJoga(estado)
        val quem = vivas.keys.firstOrNull { vivas.getValue(it).casa == origem }
        return quem != null &&
            conselheiro.ofereceSozinha(
                confiancas.faixa(confiancas.efetiva(confianca, quem, vivas)),
                quem,
                estado.semente,
                estado.lances.size,
            )
    }

    /** O nome do personagem [quem] no elenco (texto de jogo, ADR-008). */
    fun nomeDe(quem: IdPersonagem): String = catalogos.personagem(quem).nome

    /** As peças com identidade do exército de quem tem a vez, com o tipo atual e a casa. */
    private fun vivasDeQuemJoga(estado: EstadoPartida): Map<IdPersonagem, PecaEmJogo> {
        val vez = estado.posicao.vez
        return Identidades
            .aposLances(estado.inicial, estado.lances)
            .filterValues { it.cor == vez }
            .entries
            .associate { (casa, identidade) ->
                identidade.personagem to PecaEmJogo(requireNotNull(estado.posicao[casa]).tipo, casa)
            }
    }

    private fun maisSabia(
        vivas: Set<IdPersonagem>,
        xp: XpDoExercito,
        confianca: ConfiancaDoExercito,
    ): IdPersonagem? =
        IdPersonagem.TODOS
            .filter { it in vivas }
            // maxWith devolve o primeiro dos empatados: a ordem do elenco desempata
            .maxWithOrNull(
                compareBy<IdPersonagem> { balanceamento.sabedoria.nivelPara(xp.de(it)).nivel }
                    .thenBy { confianca.de(it) },
            )
}

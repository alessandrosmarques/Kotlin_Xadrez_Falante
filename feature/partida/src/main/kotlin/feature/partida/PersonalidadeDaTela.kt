package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AvaliacaoDeLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeDaPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeEmJogo
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.ReacaoAoToque
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PainelDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PersonalidadeNaTela
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Dica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.EstadoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.DetectorDeTaticas
import kotlin.math.roundToInt

/**
 * A personalidade da partida aberta na tela (passo 42): guarda a [PersonalidadeDaPartida] e o
 * exército guardado, e traduz o que acontece na tela em registros. Toda regra é do domínio
 * ([PersonalidadeEmJogo]); aqui só se junta o estado, para o `PartidaViewModel` não crescer.
 *
 * Não é segura entre threads: o ViewModel a usa só no fio principal.
 */
internal class PersonalidadeDaTela(balanceamento: BalanceamentoDaPersonalidade) {
    private val emJogo = PersonalidadeEmJogo(balanceamento)
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)

    /** A personalidade da partida aberta. */
    var atual: PersonalidadeDaPartida = emJogo.nova(ModoDePartida.DoisJogadores, emJogo.exercitoNovo())
        private set

    /** O exército guardado entre partidas, atualizado a cada gravação (passo 42). */
    var guardado: ExercitoSalvo = emJogo.exercitoNovo()
        private set

    /** O exército lido do banco ao abrir a tela (ou um novo, na primeira vez). */
    fun carregarGuardado(exercito: ExercitoSalvo?) {
        guardado = exercito ?: emJogo.exercitoNovo()
    }

    /** Uma partida nova no [modo], a partir do exército guardado. */
    fun comecar(modo: ModoDePartida) {
        atual = emJogo.nova(modo, guardado)
    }

    /** A partida retomada: a personalidade gravada ou, numa partida de antes do passo 42, uma nova. */
    fun retomar(
        gravada: PersonalidadeDaPartida?,
        modo: ModoDePartida,
    ) {
        atual = gravada ?: emJogo.nova(modo, guardado)
    }

    /** O [lance] vai ser jogado no [ply] (refazer devolve os registros do lance desfeito). */
    fun aoJogar(
        ply: Int,
        lance: Lance,
    ) {
        atual = atual.aoJogar(ply, lance)
    }

    /** A partida voltou para [meiosLances] lances; [lances] é o histórico de antes. */
    fun desfazerAte(
        meiosLances: Int,
        lances: List<Lance>,
    ) {
        atual = atual.desfazerAte(meiosLances, lances)
    }

    /** Se o lance do [ply] precisa de análise: o lado tem personalidade e ainda não foi analisado. */
    fun precisaAnalisar(
        partida: EstadoPartida,
        ply: Int,
    ): Boolean = atual.lado(partida.posicoes[ply].vez) != null && !atual.jaAnalisado(ply)

    /** A análise do lance do [ply] chegou (passo 34). */
    fun registrarAnalise(
        partida: EstadoPartida,
        ply: Int,
        avaliacao: AvaliacaoDeLance,
    ) {
        atual =
            atual.registrar(partida.posicoes[ply].vez, Registro.LanceAnalisado(ply, avaliacao.melhor, avaliacao.jogado))
    }

    /**
     * O lance da dica mostrada antes do [ply], se o jogador jogou outro: precisa ser avaliado para
     * saber se ele jogou pior que a dica (doc 05 §2.3).
     */
    fun dicaIgnorada(
        partida: EstadoPartida,
        ply: Int,
    ): Lance? {
        val cor = partida.posicoes[ply].vez
        val dica =
            atual
                .lado(cor)
                ?.registros
                ?.filterIsInstance<Registro.DicaMostrada>()
                ?.lastOrNull { it.ply == ply }
        if (dica == null || dica.lance == partida.lances[ply].uci) return null
        return partida.posicoes[ply].let { posicao ->
            GeradorLegal
                .lances(posicao)
                .firstOrNull { it.uci == dica.lance }
        }
    }

    /** O CPL do lance da dica ignorada no [ply]. */
    fun registrarDicaAvaliada(
        partida: EstadoPartida,
        ply: Int,
        cpl: Int,
    ) {
        atual = atual.registrar(partida.posicoes[ply].vez, Registro.DicaAvaliada(ply, cpl))
    }

    /** A [dica] com lance foi mostrada na posição atual da [partida]. */
    fun registrarDica(
        partida: EstadoPartida,
        dica: Dica,
    ) {
        val lance = dica.lance ?: return
        atual = atual.registrar(partida.posicao.vez, Registro.DicaMostrada(partida.lances.size, dica.quem, lance.uci))
    }

    /**
     * O jogador tocou na peça da [casa]: obedece, reclama ou recusa (a recusa fica registrada).
     *
     * @param recusasLigadas falso com "Recusas desligadas" nas configurações (Q3): a peça só reclama.
     */
    fun tocar(
        partida: EstadoPartida,
        casa: Casa,
        recusasLigadas: Boolean = true,
    ): ReacaoAoToque? {
        val reacao = emJogo.tocar(atual, partida, casa, recusasLigadas) ?: return null
        atual = reacao.personalidade
        return reacao
    }

    /** O exército de quem joga agora, ou `null` se ele não tem personalidade. */
    fun deQuemJoga(partida: EstadoPartida): EstadoDoExercito? = emJogo.estado(atual, partida.posicao.vez, partida)

    /** XP do começo da partida (o nível não muda no meio) e confiança atual de quem joga, para a dica. */
    fun paraDica(partida: EstadoPartida): Pair<XpDoExercito, ConfiancaDoExercito> {
        val estado = deQuemJoga(partida)
        return (estado?.xpNoInicio ?: XpDoExercito.novo()) to (estado?.confianca ?: confiancas.exercitoNovo())
    }

    /** O exército a gravar com este estado da partida (e guarda para a próxima), ou `null`. */
    fun paraGravar(partida: EstadoPartida): ExercitoSalvo? =
        emJogo.exercitoParaGuardar(atual, partida)?.also {
            guardado =
                it
        }
}

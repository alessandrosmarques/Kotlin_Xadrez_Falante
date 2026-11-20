package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeDaPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeEmJogo
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PainelDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PersonalidadeNaTela
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.EstadoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.DetectorDeTaticas
import kotlin.math.roundToInt

/**
 * O retrato da personalidade para a tela (passo 43): moral, rostos e o painel da peça tocada, a
 * partir da [PersonalidadeDaPartida] e dos catálogos. Toda regra é do domínio; aqui só se junta.
 */
internal class RetratoDaPersonalidade(
    private val balanceamento: BalanceamentoDaPersonalidade,
    private val catalogos: Catalogos,
) {
    private val emJogo = PersonalidadeEmJogo(balanceamento)
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)

    // A tela é montada a cada décimo de segundo (relógio): o retrato só é refeito se algo mudou
    private var retrato:
        Pair<Triple<EstadoPartida, PersonalidadeDaPartida, Pair<Cor, IdPersonagem>?>, PersonalidadeNaTela>? = null

    /**
     * O que a tela mostra da personalidade (passo 43): a moral do exército em foco (o de quem joga,
     * ou o do jogador na vez do computador), o rosto de cada peça com personalidade e o painel de
     * [quem] (a última peça tocada), se ela ainda está no tabuleiro.
     */
    fun naTela(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
        quem: Pair<Cor, IdPersonagem>?,
    ): PersonalidadeNaTela {
        val anterior = retrato
        if (anterior != null) {
            val (chave, valor) = anterior
            if (chave.first === partida && chave.second === personalidade && chave.third == quem) return valor
        }
        return montarRetrato(personalidade, partida, quem).also { retrato = Triple(partida, personalidade, quem) to it }
    }

    private fun montarRetrato(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
        quem: Pair<Cor, IdPersonagem>?,
    ): PersonalidadeNaTela {
        val estados =
            personalidade.lados.associate { lado ->
                lado.cor to
                    requireNotNull(emJogo.estado(personalidade, lado.cor, partida))
            }
        if (estados.isEmpty()) return PersonalidadeNaTela()
        val emFoco = estados[partida.posicao.vez] ?: estados.values.first()
        val rostos = mutableMapOf<Casa, ExpressaoBase>()
        var painel: PainelDaPeca? = null
        estados.forEach { (cor, estado) ->
            // Atacada e sem defesa = tática a favor do adversário
            val ameacadas = DetectorDeTaticas.pecasPenduradas(partida.posicao, cor.oposta).map { it.casa }.toSet()
            estado.vivas.forEach { (id, peca) ->
                val efetiva = confiancas.efetiva(estado.confianca, id, estado.vivas)
                val faixa = confiancas.faixa(efetiva)
                val humor = Humor.de(faixa, peca.casa in ameacadas)
                val personagem = catalogos.personagem(id)
                val rosto = Humor.modular(catalogos.temperamentoDe(personagem).expressaoBase, humor)
                rostos[peca.casa] = rosto
                if (quem == cor to id) painel = painelDe(id, cor, peca.tipo, rosto, humor, efetiva, faixa, estado)
            }
        }
        return PersonalidadeNaTela(confiancas.moral(emFoco.confianca, emFoco.vivas).roundToInt(), rostos, painel)
    }

    @Suppress("LongParameterList") // Junta o que já foi calculado para a peça
    private fun painelDe(
        id: IdPersonagem,
        cor: Cor,
        tipo: TipoPeca,
        rosto: ExpressaoBase,
        humor: Humor,
        efetiva: Double,
        faixa: FaixaDeComportamento,
        estado: EstadoDoExercito,
    ): PainelDaPeca {
        val personagem = catalogos.personagem(id)
        val escada = balanceamento.sabedoria
        val nivel = escada.nivelPara(estado.xpNoInicio.de(id))
        return PainelDaPeca(
            nome = personagem.nome,
            codigo = id.codigo,
            sotaque = catalogos.sotaqueDe(personagem).nome,
            tipo = tipo,
            cor = cor,
            rosto = rosto,
            humor = humor,
            confianca = efetiva.roundToInt(),
            faixa = faixa,
            nivel = nivel.nivel,
            niveis = escada.niveis.size,
            xp = estado.xp.de(id),
            xpDoNivel = nivel.xpMinimo,
            xpDoProximo = escada.niveis.getOrNull(nivel.nivel)?.xpMinimo,
        )
    }
}

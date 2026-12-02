package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.Falas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.PedidoDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ValorDaVariavel
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeDaPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeEmJogo
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PainelDaPeca
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PecaNoResumo
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.PersonalidadeNaTela
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado.ResumoNaTela
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.EstadoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.FalaDeEncerramento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ResumoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.DetectorDeTaticas
import kotlin.math.roundToInt

/**
 * O retrato da personalidade para a tela (passo 43): moral, rostos e o painel da peça tocada, a
 * partir da [PersonalidadeDaPartida] e dos catálogos. Toda regra é do domínio; aqui só se junta.
 *
 * @param nomeDe o nome do personagem na tela: o apelido do perfil, se houver (passo 54).
 */
internal class RetratoDaPersonalidade(
    private val balanceamento: BalanceamentoDaPersonalidade,
    private val catalogos: Catalogos,
    private val falas: Falas,
    private val nomeDe: (IdPersonagem) -> String = { catalogos.personagem(it).nome },
) {
    private val emJogo = PersonalidadeEmJogo(balanceamento)
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)

    // A tela é montada a cada décimo de segundo (relógio): o retrato só é refeito se algo mudou
    private var retrato:
        Pair<Triple<EstadoPartida, PersonalidadeDaPartida, Pair<Cor, IdPersonagem>?>, PersonalidadeNaTela>? = null

    // O resumo só muda quando a partida acaba ou é desfeita
    private var resumo: Pair<Pair<EstadoPartida, PersonalidadeDaPartida>, List<ResumoNaTela>>? = null

    // As skins do exército do perfil (passo 56): só o lado dele as veste
    private var corDasSkins: Cor? = null
    private var skins: Map<IdPersonagem, SkinDaPeca> = emptyMap()

    /**
     * Veste o exército da [cor] (o do perfil, contra a IA) com as [skins] escolhidas na tela do
     * exército; `null` deixa todos na clássica (modo de 2 jogadores).
     */
    fun vestir(
        cor: Cor?,
        skins: Map<IdPersonagem, SkinDaPeca>,
    ) {
        corDasSkins = cor
        this.skins = if (cor == null) emptyMap() else skins
        retrato = null
        resumo = null
    }

    private fun skinDe(
        cor: Cor,
        id: IdPersonagem,
    ): SkinDaPeca = if (cor == corDasSkins) skins[id] ?: SkinDaPeca.CLASSICA else SkinDaPeca.CLASSICA

    /**
     * O resumo de cada exército com personalidade, com a partida encerrada (passo 44); vazio
     * enquanto ela não acabou.
     */
    fun resumo(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
    ): List<ResumoNaTela> {
        if (!partida.acabou) return emptyList()
        resumo?.let { (chave, valor) -> if (chave.first === partida && chave.second === personalidade) return valor }
        return emJogo
            .resumo(personalidade, partida)
            .map { resumoNaTela(it, partida) }
            .also { resumo = (partida to personalidade) to it }
    }

    private fun resumoNaTela(
        exercito: ResumoDoExercito,
        partida: EstadoPartida,
    ): ResumoNaTela =
        ResumoNaTela(
            cor = exercito.cor,
            moralAntes = exercito.moralAntes,
            moralDepois = exercito.moralDepois,
            pecas =
                exercito.pecas.map { peca ->
                    val personagem = catalogos.personagem(peca.id)
                    // No fim não há ameaça: o rosto é só o da confiança com que a peça terminou
                    val humor = Humor.de(confiancas.faixa(peca.confiancaDepois.toDouble()), ameacada = false)
                    PecaNoResumo(
                        nome = nomeDe(peca.id),
                        tipo = peca.id.tipo,
                        rosto = Humor.modular(catalogos.temperamentoDe(personagem).expressaoBase, humor),
                        confiancaAntes = peca.confiancaAntes,
                        confiancaDepois = peca.confiancaDepois,
                        xpGanho = peca.xpGanho,
                        nivelAntes = peca.nivelAntes,
                        nivelDepois = peca.nivelDepois,
                        sobreviveu = peca.sobreviveu,
                        skin = skinDe(exercito.cor, peca.id),
                        codigo = peca.id.codigo,
                    )
                },
            quemFala = nomeDe(exercito.fala.quem),
            fala = falaDeEncerramento(exercito.fala, partida),
        )

    /**
     * A fala de encerramento pelo banco (passo 48), no sotaque e no temperamento de quem fala. O
     * resumo não é balão: mostra a fala mesmo com a frequência baixa.
     */
    private fun falaDeEncerramento(
        fala: FalaDeEncerramento,
        partida: EstadoPartida,
    ): String? {
        val situacao = SituacaoDaFala.doCodigo(fala.situacao.codigo) ?: return null
        val pedido =
            PedidoDeFala(
                situacao = situacao,
                quem = fala.quem,
                semente = partida.semente,
                ply = partida.lances.size,
                variaveis = mapOf("nivel" to ValorDaVariavel.Texto(fala.nivel.toString())),
            )
        return falas.selecionar(pedido, FrequenciaDeFalas.MUITA)?.texto
    }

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
        val vestidas = mutableMapOf<Casa, SkinDaPeca>()
        val nomes = mutableMapOf<Casa, String>()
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
                nomes[peca.casa] = nomeDe(id)
                skinDe(cor, id).takeIf { it != SkinDaPeca.CLASSICA }?.let { vestidas[peca.casa] = it }
                if (quem == cor to id) painel = painelDe(id, cor, peca.tipo, rosto, humor, efetiva, faixa, estado)
            }
        }
        return PersonalidadeNaTela(
            confiancas.moral(emFoco.confianca, emFoco.vivas).roundToInt(),
            rostos,
            painel,
            vestidas,
            nomes,
        )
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
            nome = nomeDe(id),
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
            skin = skinDe(cor, id),
        )
    }
}

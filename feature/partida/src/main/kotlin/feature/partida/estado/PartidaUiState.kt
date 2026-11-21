package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.dominio.config.TemaDoTabuleiro
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.fim.Reivindicacao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.San

/**
 * Tempo de cada lado no relógio, em milissegundos, no instante em que o estado foi montado.
 *
 * @property correndo se o tempo de quem tem a vez está correndo agora.
 */
data class TempoNaTela(
    val brancasMs: Long,
    val pretasMs: Long,
    val correndo: Boolean,
) {
    /** Tempo de [cor]. */
    fun de(cor: Cor): Long = if (cor == Cor.BRANCA) brancasMs else pretasMs
}

/**
 * A peça tocada reclamou ([recusou] falso: ela vai) ou recusou o lance (passo 42).
 *
 * @property quem o nome do personagem.
 */
data class AvisoDaPeca(
    val quem: String,
    val recusou: Boolean,
)

/**
 * O que a tela da partida mostra (fluxo unidirecional, doc 04): só leitura, montado pelo
 * [io.github.alessandrosmarques.xadrezbruxo.feature.partida.PartidaViewModel] a partir do
 * [EstadoPartida]. Nenhuma regra é calculada aqui; os valores vêm prontos do domínio.
 *
 * @property empatesDisponiveis empates que quem joga pode pedir agora (50 lances, tripla repetição).
 * @property tempo relógio dos dois lados, ou `null` numa partida sem relógio.
 * @property girado tabuleiro visto pelo lado das pretas (pretas embaixo).
 * @property meiosLances lances jogados, contando os dois lados separadamente.
 * @property lancesSan os lances em notação algébrica em português (`e4`, `Cf3`, `O-O`), na ordem.
 * @property carregada `false` enquanto a partida gravada ainda está sendo lida (passo 27).
 * @property corDaIa a cor do computador no modo contra a IA, ou `null` com 2 jogadores (passo 33).
 * @property nivelIaId id do nível da IA (`aprendiz`…`arquimago`), para o nome no `strings.xml`.
 * @property pensando o computador está pensando no lance: o tabuleiro fica travado.
 * @property falhaIa o motor não respondeu; a tela oferece tentar de novo.
 * @property cplPorLance perda em centipeões de cada lance do jogador já analisado, pelo índice do
 *   lance na partida (passo 34). Não aparece na tela: alimenta a personalidade (passo 42).
 * @property dica a última dica, até o próximo lance (passo 41).
 * @property aviso a peça tocada reclamou ou recusou (passo 42); some no próximo toque ou lance.
 * @property chaveDaSelecao muda quando a tela precisa soltar a peça selecionada (recusa).
 * @property personalidade moral, rostos e o painel da peça tocada (passo 43).
 * @property buscandoDica a peça está pensando na dica (o motor responde em até 1 s).
 * @property resumo o resumo de cada exército com personalidade, no fim da partida (passo 44).
 * @property balao a fala de uma peça, num balão sobre ela (passo 49); um por vez.
 * @property guia o passo da primeira partida guiada na tela (passo 52); com ele, o tabuleiro espera.
 * @property animacoesReduzidas "Reduzir animações" das configurações (passo 55).
 * @property temaDoTabuleiro as cores do tabuleiro, das configurações (passo 56).
 */
data class PartidaUiState(
    val posicao: Posicao,
    val ultimoLance: Lance?,
    val vez: Cor,
    val emXeque: Boolean,
    val resultado: ResultadoPartida?,
    val podeDesfazer: Boolean,
    val empatesDisponiveis: Set<Reivindicacao>,
    val tempo: TempoNaTela? = null,
    val girado: Boolean = false,
    val meiosLances: Int = 0,
    val lancesSan: List<String> = emptyList(),
    val carregada: Boolean = true,
    val corDaIa: Cor? = null,
    val nivelIaId: String? = null,
    val pensando: Boolean = false,
    val falhaIa: Boolean = false,
    val cplPorLance: Map<Int, Int> = emptyMap(),
    val dica: DicaNaTela? = null,
    val buscandoDica: Boolean = false,
    val aviso: AvisoDaPeca? = null,
    val chaveDaSelecao: Int = 0,
    val personalidade: PersonalidadeNaTela = PersonalidadeNaTela(),
    val resumo: List<ResumoNaTela> = emptyList(),
    val balao: BalaoNaTela? = null,
    val guia: GuiaNaTela? = null,
    val animacoesReduzidas: Boolean = false,
    val temaDoTabuleiro: TemaDoTabuleiro = TemaDoTabuleiro.PAPEL,
) {
    /** Lances completos, como no placar (um de cada lado conta como um). */
    val lancesCompletos: Int
        get() = (meiosLances + 1) / 2

    /** Se a partida é contra o computador. */
    val contraIa: Boolean
        get() = corDaIa != null

    /** Se o jogador pode tocar no tabuleiro: partida em andamento e, contra a IA, na vez dele. */
    val tabuleiroLiberado: Boolean
        get() = resultado == null && vez != corDaIa && guia == null
}

/** Estado de tela do [EstadoPartida]. */
internal fun EstadoPartida.paraUiState(
    tempo: TempoNaTela? = null,
    girado: Boolean = false,
    carregada: Boolean = true,
): PartidaUiState =
    PartidaUiState(
        posicao = posicao,
        ultimoLance = ultimoLance,
        vez = posicao.vez,
        emXeque = emXeque,
        resultado = resultado,
        podeDesfazer = lances.isNotEmpty(),
        empatesDisponiveis = if (acabou) emptySet() else situacao.reivindicacoes,
        tempo = tempo,
        girado = girado,
        meiosLances = lances.size,
        // Cada lance é escrito na posição de antes dele (desambiguação, xeque e mate)
        lancesSan = lances.mapIndexed { i, lance -> San.escrever(posicoes[i], lance) },
        carregada = carregada,
    )

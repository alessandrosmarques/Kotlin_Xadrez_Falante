package io.github.alessandrosmarques.xadrezbruxo.dominio.ia

/** Quantas análises entram na média que decide a próxima profundidade. */
private const val JANELA = 3

/**
 * Números da avaliação dos lances (CPL, passo 34), do `balanceamento.json`.
 *
 * @property profundidadeInicial profundidade da primeira análise (doc 07 §5: padrão 10).
 * @property profundidadeMinima menor profundidade aceita: abaixo disso o CPL vira ruído.
 * @property profundidadeMaxima maior profundidade, mesmo num aparelho rápido.
 * @property tempoAlvoMs quanto cada análise deve levar; o critério do passo é menos de 1 s.
 */
data class ConfiguracaoCpl(
    val profundidadeInicial: Int,
    val profundidadeMinima: Int,
    val profundidadeMaxima: Int,
    val tempoAlvoMs: Long,
) {
    init {
        require(profundidadeMinima in 1..profundidadeInicial && profundidadeInicial <= profundidadeMaxima) {
            "profundidades fora de ordem: $profundidadeMinima ≤ $profundidadeInicial ≤ $profundidadeMaxima"
        }
        require(tempoAlvoMs > 0) { "tempo-alvo precisa ser positivo: $tempoAlvoMs" }
    }
}

/**
 * A profundidade da análise ajustada ao aparelho (passo 34): a média das últimas análises acima do
 * tempo-alvo baixa um nível; abaixo da metade do alvo sobe um. Cada nível a mais custa bem mais
 * que o anterior, por isso a faixa morta entre a metade e o alvo evita que a profundidade fique
 * oscilando. Não é segura entre threads: quem usa serializa as chamadas.
 */
class ProfundidadeAdaptativa(private val configuracao: ConfiguracaoCpl) {
    private val ultimas = ArrayDeque<Long>()

    /** A profundidade da próxima análise. */
    var atual: Int = configuracao.profundidadeInicial
        private set

    /** Registra quanto a última análise levou e ajusta a profundidade. */
    fun registrar(duracaoMs: Long) {
        ultimas.addLast(duracaoMs)
        if (ultimas.size > JANELA) ultimas.removeFirst()
        val media = ultimas.average()
        val anterior = atual
        atual =
            when {
                media > configuracao.tempoAlvoMs -> (atual - 1).coerceAtLeast(configuracao.profundidadeMinima)
                media < configuracao.tempoAlvoMs / 2.0 -> (atual + 1).coerceAtMost(configuracao.profundidadeMaxima)
                else -> atual
            }
        // A média antiga era de outra profundidade: recomeça a contar na nova
        if (atual != anterior) ultimas.clear()
    }
}

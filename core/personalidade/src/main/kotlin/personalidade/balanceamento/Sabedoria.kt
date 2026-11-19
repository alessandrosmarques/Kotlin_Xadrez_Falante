package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

/** Id de nível: kebab-case sem acento (doc 15 §2). */
private val ID_KEBAB = Regex("[a-z0-9]+(-[a-z0-9]+)*")

/** Que lances a dica de uma peça considera (doc 05 §3.2). */
enum class EscopoDaDica(
    /** Valor no `balanceamento.json`. */
    val codigo: String,
) {
    /** Só os lances da própria peça: "só conheço meu movimento". */
    PROPRIA_PECA("propria_peca"),

    /** Todos os lances do jogador. */
    TODOS("todos"),
    ;

    /** Escopos pelo código do arquivo. */
    companion object {
        /** O escopo do [codigo], ou `null` se não existe. */
        fun doCodigo(codigo: String): EscopoDaDica? = entries.firstOrNull { it.codigo == codigo }
    }
}

/**
 * O que a dica de um nível diz além do lance (doc 05 §3.1–3.2). Cada alcance inclui os anteriores,
 * na ordem das constantes.
 */
enum class AlcanceDaDica(
    /** Valor no `balanceamento.json`. */
    val codigo: String,
) {
    /** Só o próprio lance: "só conheço meu movimento". */
    PROPRIO_LANCE("proprio_lance"),

    /** Também avisa se a própria peça está atacada e sem defesa. */
    AMEACAS_A_SI("ameacas_a_si"),

    /** Avisa ameaças a qualquer peça do exército. */
    AMEACAS_A_TODAS("ameacas_a_todas"),

    /** Nomeia as táticas (garfo, cravada, mate…) contra nós e a favor, pelo detector das regras. */
    TATICAS("taticas"),

    /** Explica o plano com a linha principal do motor. */
    PLANO("plano"),
    ;

    /** Alcances pelo código do arquivo. */
    companion object {
        /** O alcance do [codigo], ou `null` se não existe. */
        fun doCodigo(codigo: String): AlcanceDaDica? = entries.firstOrNull { it.codigo == codigo }
    }
}

/**
 * Um nível de sabedoria (doc 05 §3). O nome para o jogador vem do `strings.xml` pelo [id].
 *
 * @property xpMinimo XP a partir do qual a peça está neste nível.
 * @property profundidade profundidade da busca da dica (doc 05 §3.2).
 * @property multipv linhas que a dica considera (o nível 5 vê 3 e explica o plano).
 * @property alcance o que a dica diz além do lance (alertas, táticas, plano).
 */
data class NivelDeSabedoria(
    val nivel: Int,
    val id: String,
    val xpMinimo: Int,
    val escopo: EscopoDaDica,
    val profundidade: Int,
    val multipv: Int,
    val alcance: AlcanceDaDica,
) {
    init {
        val campo = "sabedoria[$nivel]"
        exigir(ID_KEBAB.matches(id), campo) { "id fora do kebab-case: '$id'" }
        exigir(xpMinimo >= 0, campo) { "xp_minimo negativo: $xpMinimo" }
        exigir(profundidade in PROFUNDIDADES, campo) { "dica_profundidade fora de $PROFUNDIDADES: $profundidade" }
        exigir(multipv in MULTIPV, campo) { "dica_multipv fora de $MULTIPV: $multipv" }
    }

    private companion object {
        val PROFUNDIDADES = 1..30
        val MULTIPV = 1..5
    }
}

/**
 * Os níveis de sabedoria, do primeiro ao último (doc 05 §3.1). A escada precisa começar no nível 1
 * com 0 XP e subir sem pular nem voltar: mais XP, mais profundidade e escopo nunca menor.
 */
data class EscadaDeSabedoria(val niveis: List<NivelDeSabedoria>) {
    init {
        exigir(niveis.isNotEmpty(), "sabedoria") { "sem níveis" }
        exigir(
            niveis.map { it.nivel } == (1..niveis.size).toList(),
            "sabedoria",
        ) { "numere os níveis 1, 2, 3… em ordem" }
        exigir(niveis.first().xpMinimo == 0, "sabedoria[1]") { "o primeiro nível começa em 0 XP" }
        exigir(niveis.map { it.id }.toSet().size == niveis.size, "sabedoria") { "id repetido" }
        niveis.zipWithNext().forEach { (abaixo, acima) ->
            val campo = "sabedoria[${acima.nivel}]"
            exigir(
                acima.xpMinimo > abaixo.xpMinimo,
                campo,
            ) { "xp_minimo precisa ser maior que o do nível ${abaixo.nivel}" }
            exigir(
                acima.profundidade >= abaixo.profundidade,
                campo,
            ) { "dica_profundidade menor que a do nível ${abaixo.nivel}" }
            exigir(acima.escopo >= abaixo.escopo, campo) { "dica_escopo menor que o do nível ${abaixo.nivel}" }
            exigir(acima.alcance >= abaixo.alcance, campo) { "dica_alcance menor que o do nível ${abaixo.nivel}" }
        }
    }

    /** O nível de quem tem [xp] pontos: o mais alto cujo mínimo ele alcançou. */
    fun nivelPara(xp: Int): NivelDeSabedoria = niveis.last { xp >= it.xpMinimo }
}

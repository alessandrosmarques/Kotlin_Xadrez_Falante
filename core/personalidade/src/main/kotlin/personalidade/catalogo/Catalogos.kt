package io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem

/**
 * Como a peça fala (ADR-008, doc 05 §1.1): o nome e a marca na fala são texto de jogo, por idioma,
 * no próprio catálogo.
 *
 * @property vocabulario palavras típicas, para quem escreve as falas (pode ficar vazio).
 * @property ativo falso num sotaque aposentado: o id nunca é reaproveitado nem apagado, porque
 *   perfis salvos e falas podem apontar para ele.
 */
data class Sotaque(
    val id: String,
    val nome: String,
    val marca: String,
    val vocabulario: List<String>,
    val voz: VozDoSotaque,
    val ativo: Boolean,
)

/** Base da voz do sotaque para o áudio opcional (doc 06 §2). [locale] só para estrangeiros. */
data class VozDoSotaque(
    val tom: Ajuste,
    val velocidade: Ajuste,
    val locale: String?,
)

/** Ajuste de tom ou velocidade da voz em relação ao padrão. */
enum class Ajuste(
    /** Valor no arquivo. */
    val codigo: String,
) {
    MENOR("menor"),
    PADRAO("padrao"),
    MAIOR("maior"),
}

/**
 * Como a peça se comporta na fala e no rosto (ADR-008, doc 05 §1.1). Não muda número nenhum: todo
 * personagem segue o mesmo modelo de confiança.
 *
 * @property estiloDeFala tags que as falas podem usar para preferir este temperamento.
 */
data class Temperamento(
    val id: String,
    val nome: String,
    val comportamento: String,
    val expressaoBase: ExpressaoBase,
    val estiloDeFala: List<String>,
    val ativo: Boolean,
)

/**
 * O rosto de partida do temperamento (doc 05 §1.1), que o humor modula (passo 43). Os códigos são
 * os mesmos da `Expressao` desenhada no `:core:ui`; o olhar é a intenção (centro, para a frente,
 * inquieto), que vira direção no desenho.
 */
data class ExpressaoBase(
    val sobrancelha: String,
    val boca: String,
    val pose: String,
    val olhar: String,
    val palpebra: Boolean,
    val suor: Boolean,
) {
    /** Os códigos aceitos em cada parte do rosto. */
    companion object {
        /** Sobrancelhas do desenho (`Sobrancelha` do `:core:ui`). */
        val SOBRANCELHAS = setOf("nenhuma", "bravo", "preocupado", "neutro")

        /** Bocas do desenho (`Boca` do `:core:ui`). */
        val BOCAS = setOf("sorriso", "reto", "o", "dentes", "careta", "torto", "triste")

        /** Poses do desenho (`Pose` do `:core:ui`). */
        val POSES = setOf("baixo", "cintura", "acima")

        /** Intenções do olhar. */
        val OLHARES = setOf("centro", "frente", "inquieto")
    }
}

/**
 * Um personagem do elenco inicial (doc 05 §1.2): nome, sotaque e temperamento fixos pela casa de
 * origem. O jogador pode renomear depois (RF-42); sotaque e temperamento não mudam.
 */
data class Personagem(
    val id: IdPersonagem,
    val nome: String,
    val sotaqueId: String,
    val temperamentoId: String,
)

/**
 * Os três catálogos, já validados entre si (ADR-008): todo id do elenco existe nos catálogos.
 *
 * @property elenco os 16 personagens, na ordem do doc 05 §1.
 */
data class Catalogos(
    val sotaques: List<Sotaque>,
    val temperamentos: List<Temperamento>,
    val elenco: List<Personagem>,
) {
    /** O personagem do [id]. */
    fun personagem(id: IdPersonagem): Personagem = elenco.first { it.id == id }

    /** O sotaque do [personagem]. */
    fun sotaqueDe(personagem: Personagem): Sotaque = sotaques.first { it.id == personagem.sotaqueId }

    /** O temperamento do [personagem]. */
    fun temperamentoDe(personagem: Personagem): Temperamento =
        temperamentos.first { it.id == personagem.temperamentoId }
}

package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

/** Quanto o olhar "para a frente" sobe ou desce: a peça olha para o lado do adversário. */
private const val OLHAR_PARA_A_FRENTE = 0.6f

/** O olhar inquieto vai para o lado e um pouco para cima. */
private const val OLHAR_INQUIETO_X = 0.7f
private const val OLHAR_INQUIETO_Y = -0.3f

/**
 * O rosto pelos códigos do catálogo de temperamentos (doc 05 §1.2, `expressao_base`): o nome em
 * minúsculas de cada parte do desenho e a intenção do olhar (`centro`, `frente`, `inquieto`). As
 * telas da partida e do exército desenham o mesmo rosto a partir dos mesmos códigos.
 *
 * @param embaixo a peça está no lado de baixo da tela: "para a frente" é para cima.
 */
@Suppress("LongParameterList") // Os seis códigos do catálogo e o lado da peça na tela
fun rostoPorCodigo(
    sobrancelha: String,
    boca: String,
    pose: String,
    olhar: String,
    palpebra: Boolean,
    suor: Boolean,
    embaixo: Boolean,
): Expressao {
    val (x, y) =
        when (olhar) {
            "frente" -> 0f to if (embaixo) -OLHAR_PARA_A_FRENTE else OLHAR_PARA_A_FRENTE
            "inquieto" -> OLHAR_INQUIETO_X to OLHAR_INQUIETO_Y
            else -> 0f to 0f
        }
    return Expressao(
        olharX = x,
        olharY = y,
        sobrancelha = Sobrancelha.entries.first { it.name.lowercase() == sobrancelha },
        boca = Boca.entries.first { it.name.lowercase() == boca },
        pose = Pose.entries.first { it.name.lowercase() == pose },
        palpebra = palpebra,
        suor = suor,
    )
}

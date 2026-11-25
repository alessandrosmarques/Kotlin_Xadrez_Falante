package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/** Pesos de liderança do doc 05 §2.2. */
internal val PESOS =
    mapOf(
        TipoPeca.PEAO to 1,
        TipoPeca.CAVALO to 3,
        TipoPeca.BISPO to 3,
        TipoPeca.TORRE to 4,
        TipoPeca.DAMA to 6,
        TipoPeca.REI to 6,
    )

/** A recusa e a insistência do doc 05 §2.5. */
internal val RECUSA_DO_DOC05 =
    RegrasDeRecusa(
        base = 0.2,
        fator = 0.5,
        expoente = 2.0,
        lancesEntreRecusas = 6,
        insistenciasMinimas = 1,
        insistenciasMaximas = 3,
        aoCeder = -5,
    )

/** As regras de confiança do doc 05 §2, como estão no `balanceamento.json` do app. */
internal fun regrasDeConfiancaDoDoc05() =
    RegrasDeConfianca(
        inicial = 60,
        minima = 0,
        maxima = 100,
        regressaoEntrePartidas = 0.2,
        pesoDeLideranca = PESOS,
        pesoDaMoral = 0.2,
        faixas = FaixasDeConfianca(leal = 70, neutra = 40, desconfiada = 30),
        chanceDeReclamar = 0.35,
        recusa = RECUSA_DO_DOC05,
        porCpl =
            listOf(
                FaixaDeCpl(10, 3),
                FaixaDeCpl(50, 1),
                FaixaDeCpl(100, -2),
                FaixaDeCpl(300, -5),
                FaixaDeCpl(null, -10, demais = -1),
            ),
        dica =
            VariacoesDaDica(
                seguida = 4,
                perdaParaIgnorada = 100,
                ignorada = -6,
                diferencaDeRespeito = 30,
                respeito = 1,
            ),
        sacrificioAToa = SacrificioAToa(quedaMinima = 150, lancesDepois = 2, raio = 2, vizinhas = -6, demais = -2),
        sacrificioComProposito = 1,
        fimDaPartida = VariacoesDoFim(vitoria = 10, empate = 2, derrota = -5, abandono = -8),
        dicaEspontanea = DicaEspontanea(leal = 0.3, neutra = 0.1),
    )

/** Valor das peças capturáveis (doc 05 §3.3). */
internal val VALORES =
    mapOf(
        TipoPeca.PEAO to 1,
        TipoPeca.CAVALO to 3,
        TipoPeca.BISPO to 3,
        TipoPeca.TORRE to 5,
        TipoPeca.DAMA to 9,
    )

/** A escada de sabedoria do doc 05 §3.1–3.2. */
internal fun escadaDoDoc05() =
    EscadaDeSabedoria(
        listOf(
            NivelDeSabedoria(1, "aprendiz", 0, EscopoDaDica.PROPRIA_PECA, 1, 1, AlcanceDaDica.PROPRIO_LANCE),
            NivelDeSabedoria(2, "iniciado", 100, EscopoDaDica.PROPRIA_PECA, 4, 1, AlcanceDaDica.AMEACAS_A_SI),
            NivelDeSabedoria(3, "adepto", 300, EscopoDaDica.TODOS, 8, 1, AlcanceDaDica.AMEACAS_A_TODAS),
            NivelDeSabedoria(4, "mago", 700, EscopoDaDica.TODOS, 12, 1, AlcanceDaDica.TATICAS),
            NivelDeSabedoria(5, "arquimago", 1500, EscopoDaDica.TODOS, 16, 3, AlcanceDaDica.PLANO),
        ),
    )

/** A tabela de XP do doc 05 §3.3. */
internal fun tabelaDeXpDoDoc05() =
    TabelaDeXp(
        participar = 5,
        lance = 2,
        capturaPorValor = 3,
        valorDaPeca = VALORES,
        xeque = 5,
        xequeMate = 30,
        dicaSeguida = 6,
        capturada = 8,
        sobreviver = 15,
        vitoria = 20,
        empate = 8,
        promocao = 25,
    )

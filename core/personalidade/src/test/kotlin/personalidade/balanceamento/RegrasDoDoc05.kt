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

/** As regras de confiança do doc 05 §2, como estão no `balanceamento.json` do app. */
internal fun regrasDeConfiancaDoDoc05() =
    RegrasDeConfianca(
        inicial = 60,
        minima = 0,
        maxima = 100,
        regressaoEntrePartidas = 0.2,
        pesoDeLideranca = PESOS,
        pesoDaMoral = 0.3,
        faixas = FaixasDeConfianca(leal = 70, neutra = 40, desconfiada = 20),
        chanceDeReclamar = 0.6,
        recusa = RegrasDeRecusa(base = 0.1, fator = 0.5, expoente = 2.0, lancesEntreRecusas = 3),
        porCpl =
            listOf(
                FaixaDeCpl(10, 3),
                FaixaDeCpl(50, 1),
                FaixaDeCpl(100, -2),
                FaixaDeCpl(300, -5),
                FaixaDeCpl(null, -10, demais = -2),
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
    )

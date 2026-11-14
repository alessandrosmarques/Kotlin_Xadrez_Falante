package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

private const val MS_POR_SEGUNDO = 1_000L
private const val SEGUNDOS_POR_MINUTO = 60L

/**
 * Ritmos de jogo da v1 (RF-06, Q9): sem relógio por padrão, ou 5, 10 e 15 minutos com incremento
 * (Fischer, somado depois de cada lance). São opções de produto, não de balanceamento.
 *
 * O que se grava (banco, rota) é o [codigo], nunca o nome da constante: renomear uma constante não
 * pode mudar a partida salva (passo 29.1).
 */
enum class ControleDeTempo(
    /**
     * Código estável, no formato `TimeControl` do PGN (§9.6): `segundos+incremento`, ou `-` sem
     * relógio. Gravado no banco: **nunca mude** o de uma constante existente.
     */
    val codigo: String,
    /** Tempo inicial de cada lado, em minutos; 0 = sem relógio. */
    val minutos: Int,
    /** Segundos somados ao tempo de quem acabou de jogar. */
    val incrementoSegundos: Int,
) {
    /** Partida sem relógio (padrão). */
    SEM_RELOGIO(codigo = "-", minutos = 0, incrementoSegundos = 0),

    /** 5 minutos + 3 segundos por lance. */
    CINCO_MAIS_TRES(codigo = "300+3", minutos = 5, incrementoSegundos = 3),

    /** 10 minutos + 5 segundos por lance. */
    DEZ_MAIS_CINCO(codigo = "600+5", minutos = 10, incrementoSegundos = 5),

    /** 15 minutos + 10 segundos por lance. */
    QUINZE_MAIS_DEZ(codigo = "900+10", minutos = 15, incrementoSegundos = 10),
    ;

    /** Se a partida tem relógio. */
    val temRelogio: Boolean
        get() = minutos > 0

    /** Tempo inicial de cada lado, em milissegundos. */
    val inicialMs: Long
        get() = minutos * SEGUNDOS_POR_MINUTO * MS_POR_SEGUNDO

    /** Incremento por lance, em milissegundos. */
    val incrementoMs: Long
        get() = incrementoSegundos * MS_POR_SEGUNDO

    /** Conversão segura a partir do código salvo. */
    companion object {
        /** O controle de código [codigo], ou [SEM_RELOGIO] se o código for desconhecido. */
        fun doCodigo(codigo: String?): ControleDeTempo = entries.firstOrNull { it.codigo == codigo } ?: SEM_RELOGIO
    }
}

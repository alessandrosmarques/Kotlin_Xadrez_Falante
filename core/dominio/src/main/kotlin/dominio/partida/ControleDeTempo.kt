package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

private const val MS_POR_SEGUNDO = 1_000L
private const val SEGUNDOS_POR_MINUTO = 60L

/**
 * Ritmos de jogo da v1 (RF-06, Q9): sem relógio por padrão, ou 5, 10 e 15 minutos com incremento
 * (Fischer, somado depois de cada lance). São opções de produto, não de balanceamento.
 */
enum class ControleDeTempo(
    /** Tempo inicial de cada lado, em minutos; 0 = sem relógio. */
    val minutos: Int,
    /** Segundos somados ao tempo de quem acabou de jogar. */
    val incrementoSegundos: Int,
) {
    /** Partida sem relógio (padrão). */
    SEM_RELOGIO(minutos = 0, incrementoSegundos = 0),

    /** 5 minutos + 3 segundos por lance. */
    CINCO_MAIS_TRES(minutos = 5, incrementoSegundos = 3),

    /** 10 minutos + 5 segundos por lance. */
    DEZ_MAIS_CINCO(minutos = 10, incrementoSegundos = 5),

    /** 15 minutos + 10 segundos por lance. */
    QUINZE_MAIS_DEZ(minutos = 15, incrementoSegundos = 10),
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

    /** Conversão segura a partir do nome salvo. */
    companion object {
        /** O controle de nome [nome], ou [SEM_RELOGIO] se o nome for desconhecido. */
        fun doNome(nome: String?): ControleDeTempo = entries.firstOrNull { it.name == nome } ?: SEM_RELOGIO
    }
}

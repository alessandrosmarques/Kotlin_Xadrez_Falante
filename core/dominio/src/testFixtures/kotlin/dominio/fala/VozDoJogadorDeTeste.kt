package io.github.alessandrosmarques.xadrezbruxo.dominio.fala

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Dublê das gravações do jogador (ADR-012): os ids gravados em memória, por perfil e peça. */
class GravacoesEmMemoria : GravacoesDoJogador {
    private val porPeca = mutableMapOf<Pair<Long, IdPersonagem>, MutableSet<String>>()

    override fun gravadas(
        perfil: Long,
        quem: IdPersonagem,
    ): Set<String> = porPeca[perfil to quem].orEmpty().toSet()

    override fun apagar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ) {
        porPeca[perfil to quem]?.remove(id)
    }

    override fun apagarTodas(
        perfil: Long,
        quem: IdPersonagem,
    ) {
        porPeca.remove(perfil to quem)
    }

    /** Marca a fala [id] de [quem] como gravada (o que o gravador faz ao salvar). */
    fun guardar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ) {
        porPeca.getOrPut(perfil to quem) { mutableSetOf() } += id
    }
}

/**
 * Dublê do gravador (ADR-012): não abre microfone. [comecar] vai a "gravando"; [parar] gera um
 * rascunho de [duracaoDoRascunhoMs] (ou nada, com [microfoneLivre] falso); [salvar] guarda nas
 * [gravacoes].
 */
class GravadorFalso(private val gravacoes: GravacoesEmMemoria) : GravadorDeVoz {
    private val _estado = MutableStateFlow<EstadoDaGravacao>(EstadoDaGravacao.Parada)
    override val estado: StateFlow<EstadoDaGravacao> = _estado

    /** Com `false`, [comecar] falha como se faltasse a permissão do microfone. */
    var microfoneLivre = true

    /** Duração do rascunho gerado; 0 simula uma gravação só de silêncio. */
    var duracaoDoRascunhoMs = 2_000L

    /** Quantas vezes o rascunho foi tocado. */
    var rascunhosOuvidos = 0
        private set

    override fun comecar(limiteMs: Long) {
        _estado.value = if (microfoneLivre) EstadoDaGravacao.Gravando(0, limiteMs) else EstadoDaGravacao.SemMicrofone
    }

    override fun parar() {
        if (_estado.value !is EstadoDaGravacao.Gravando) return
        _estado.value =
            if (duracaoDoRascunhoMs > 0) EstadoDaGravacao.Rascunho(duracaoDoRascunhoMs) else EstadoDaGravacao.Muda
    }

    override fun ouvirRascunho() {
        if (_estado.value is EstadoDaGravacao.Rascunho) rascunhosOuvidos++
    }

    override fun salvar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ): Boolean {
        if (_estado.value !is EstadoDaGravacao.Rascunho) return false
        gravacoes.guardar(perfil, quem, id)
        _estado.value = EstadoDaGravacao.Parada
        return true
    }

    override fun descartar() {
        _estado.value = EstadoDaGravacao.Parada
    }
}

package io.github.alessandrosmarques.xadrezbruxo.dominio.perfil

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Dublê dos perfis (passo 53): começa com o perfil padrão, sem nome, como o banco. */
class PerfisEmMemoria : RepositorioDePerfis {
    private val lista = MutableStateFlow(listOf(Perfil(PERFIL_PADRAO, "")))

    override fun perfis(): StateFlow<List<Perfil>> = lista

    override suspend fun criar(nome: String): Perfil? {
        if (lista.value.size >= MAXIMO_DE_PERFIS) return null
        val novo = Perfil(lista.value.maxOf { it.id } + 1, nomeDePerfil(nome))
        lista.value = lista.value + novo
        return novo
    }
}

package io.github.alessandrosmarques.xadrezbruxo.dominio.config

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Dublê das configurações (passo 52): guarda na memória e começa com as [iniciais]. */
class ConfiguracoesEmMemoria(iniciais: Configuracoes = Configuracoes()) : RepositorioDeConfiguracoes {
    private val estado = MutableStateFlow(iniciais)

    override val configuracoes: StateFlow<Configuracoes> = estado

    /** As configurações agora. */
    val atuais: Configuracoes
        get() = estado.value

    override suspend fun atualizar(mudanca: (Configuracoes) -> Configuracoes) {
        estado.value = mudanca(estado.value)
    }
}

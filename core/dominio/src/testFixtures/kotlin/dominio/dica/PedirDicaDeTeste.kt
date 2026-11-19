package io.github.alessandrosmarques.xadrezbruxo.dominio.dica

import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos

/**
 * O [PedirDica] com o `balanceamento.json` e os catálogos do app e o [motor] dado (por padrão um
 * [MotorDeDicasFalso] novo), para os testes de tela e de ViewModel.
 */
fun pedirDicaDeTeste(motor: MotorDeDicas = MotorDeDicasFalso()): PedirDica =
    PedirDica(
        motor,
        requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).personalidade,
        requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull()),
    )

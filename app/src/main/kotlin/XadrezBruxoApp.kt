package io.github.alessandrosmarques.xadrezbruxo

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Ponto de entrada do processo; o Hilt monta aqui o grafo de dependências do app. */
@HiltAndroidApp
class XadrezBruxoApp : Application()

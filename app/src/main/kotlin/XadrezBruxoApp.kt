package io.github.alessandrosmarques.xadrezbruxo

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import dagger.hilt.android.HiltAndroidApp

/** Ponto de entrada do processo; o Hilt monta aqui o grafo de dependências do app. */
@HiltAndroidApp
class XadrezBruxoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Só no debug (RNF-05, passo 58): disco ou rede na thread principal e objetos fechados
        // sem close() aparecem no logcat com a tag StrictMode. Só registra, não derruba o app,
        // para que um teste longo mostre todas as violações de uma vez.
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy
                    .Builder()
                    .detectAll()
                    .penaltyLog()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy
                    .Builder()
                    .detectAll()
                    .penaltyLog()
                    .build(),
            )
        }
    }
}

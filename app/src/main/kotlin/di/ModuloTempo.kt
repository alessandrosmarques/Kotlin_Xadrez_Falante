package io.github.alessandrosmarques.xadrezbruxo.di

import android.os.SystemClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RelogioMonotonico

/** Fonte de tempo do relógio da partida. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloTempo {
    /**
     * `elapsedRealtime` conta também o tempo com a tela apagada e não muda se a hora do aparelho
     * for acertada: o relógio de xadrez não pode pular.
     */
    @Provides
    fun relogioMonotonico(): RelogioMonotonico = RelogioMonotonico { SystemClock.elapsedRealtime() }
}

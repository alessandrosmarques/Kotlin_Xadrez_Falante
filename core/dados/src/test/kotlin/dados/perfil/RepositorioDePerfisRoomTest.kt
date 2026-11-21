package io.github.alessandrosmarques.xadrezbruxo.dados.perfil

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dados.BancoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.dados.CriarPerfilPadrao
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.Perfil
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Os perfis no Room (passo 53): o perfil 1 num banco novo, o nome limpo e no máximo 4. */
@RunWith(AndroidJUnit4::class)
class RepositorioDePerfisRoomTest {
    private lateinit var banco: BancoXadrezBruxo
    private lateinit var perfis: RepositorioDePerfisRoom

    @Before
    fun abrirBanco() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        banco =
            Room
                .inMemoryDatabaseBuilder(contexto, BancoXadrezBruxo::class.java)
                .addCallback(CriarPerfilPadrao)
                .allowMainThreadQueries()
                .build()
        perfis = RepositorioDePerfisRoom(banco.perfilDao())
    }

    @After
    fun fecharBanco() {
        banco.close()
    }

    @Test
    fun `deve comecar com o perfil 1 sem nome e criar ate 4`() =
        runTest {
            perfis.perfis().first() shouldBe listOf(Perfil(1L, ""))

            val ana = perfis.criar("  Ana  ")
            perfis.criar("Bia")
            perfis.criar("Um nome comprido demais para o menu")

            ana shouldBe Perfil(2L, "Ana")
            perfis.perfis().first().map { it.nome } shouldBe listOf("", "Ana", "Bia", "Um nome comprido dem")
            perfis.criar("Quinto").shouldBeNull()
        }
}

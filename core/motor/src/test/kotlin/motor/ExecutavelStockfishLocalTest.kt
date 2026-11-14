package io.github.alessandrosmarques.xadrezbruxo.motor

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/** Na JVM só dá para conferir a localização; a execução de verdade está no `ExecutavelStockfishTest`. */
class ExecutavelStockfishLocalTest {
    @TempDir
    lateinit var pasta: File

    @Test
    fun `nao deve estar disponivel quando o APK veio sem a ABI do aparelho`() {
        ExecutavelStockfish(File(pasta, NOME_DO_BINARIO)).disponivel shouldBe false
    }

    @Test
    fun `nao deve tratar uma pasta como executavel`() {
        val pastaComONome = File(pasta, NOME_DO_BINARIO).apply { mkdirs() }

        ExecutavelStockfish(pastaComONome).disponivel shouldBe false
    }
}

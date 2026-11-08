package io.github.alessandrosmarques.xadrezbruxo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import io.github.alessandrosmarques.xadrezbruxo.navegacao.NavegacaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme

/** Activity única do app (doc 04): todas as telas são destinos da navegação Compose. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Desenha atrás das barras do sistema; cada tela respeita as áreas seguras (safeDrawing)
        enableEdgeToEdge()
        setContent {
            XadrezBruxoTheme {
                NavegacaoXadrezBruxo()
            }
        }
    }
}

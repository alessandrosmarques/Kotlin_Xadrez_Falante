package io.github.alessandrosmarques.xadrezbruxo.feature.menu

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.MAXIMO_DE_PERFIS
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.Perfil
import io.github.alessandrosmarques.xadrezbruxo.dominio.perfil.TAMANHO_DO_NOME
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.BotaoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.componentes.CartaoXadrezBruxo

/** Identificador do botão do perfil no menu, para os testes. */
const val TAG_PERFIL = "perfil"

/** Identificador do campo do nome do perfil novo. */
const val TAG_NOME_DO_PERFIL = "nome-do-perfil"

/**
 * Os perfis do aparelho e o que joga agora (passo 53).
 *
 * @property ativo o id do perfil que joga.
 */
data class PerfisNoMenu(
    val perfis: List<Perfil> = emptyList(),
    val ativo: Long = 0,
)

/** O nome do perfil na tela: o dado pelo jogador ou, sem nome, "Jogador N" pela ordem. */
@Composable
internal fun nomeNaTela(
    perfil: Perfil,
    perfis: List<Perfil>,
): String = perfil.nome.ifBlank { stringResource(R.string.perfil_sem_nome, perfis.indexOf(perfil) + 1) }

/**
 * O perfil que joga, num botão; tocar abre a escolha (passo 53, RF-13): os perfis do aparelho e,
 * enquanto couber, um perfil novo com nome.
 */
@Composable
internal fun EscolhaDoPerfil(
    estado: PerfisNoMenu,
    aoEscolher: (Long) -> Unit,
    aoCriar: (String) -> Unit,
) {
    val ativo = estado.perfis.firstOrNull { it.id == estado.ativo } ?: return
    var aberto by rememberSaveable { mutableStateOf(false) }
    BotaoXadrezBruxo(
        stringResource(R.string.menu_perfil, nomeNaTela(ativo, estado.perfis)),
        { aberto = true },
        Modifier.testTag(TAG_PERFIL),
    )
    if (aberto) {
        DialogoDosPerfis(
            estado,
            aoEscolher = {
                aoEscolher(it)
                aberto = false
            },
            aoCriar = {
                aoCriar(it)
                aberto = false
            },
            aoFechar = { aberto = false },
        )
    }
}

@Composable
private fun DialogoDosPerfis(
    estado: PerfisNoMenu,
    aoEscolher: (Long) -> Unit,
    aoCriar: (String) -> Unit,
    aoFechar: () -> Unit,
) {
    Dialog(onDismissRequest = aoFechar) { ConteudoDosPerfis(estado, aoEscolher, aoCriar, aoFechar) }
}

/** Os perfis, o perfil novo e o fechar: o conteúdo do diálogo, separado para os testes. */
@Composable
internal fun ConteudoDosPerfis(
    estado: PerfisNoMenu,
    aoEscolher: (Long) -> Unit,
    aoCriar: (String) -> Unit,
    aoFechar: () -> Unit,
) {
    CartaoXadrezBruxo {
        Text(
            stringResource(R.string.perfil_titulo),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        estado.perfis.forEach { perfil ->
            BotaoXadrezBruxo(
                nomeNaTela(perfil, estado.perfis),
                { aoEscolher(perfil.id) },
                Modifier.fillMaxWidth(),
                destaque = perfil.id == estado.ativo,
            )
        }
        if (estado.perfis.size < MAXIMO_DE_PERFIS) {
            PerfilNovo(aoCriar)
        } else {
            Text(
                stringResource(R.string.perfil_cheio, MAXIMO_DE_PERFIS),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        BotaoXadrezBruxo(stringResource(R.string.perfil_fechar), aoFechar, Modifier.fillMaxWidth())
    }
}

/** O campo do nome e o botão de criar; o nome vazio fica "Jogador N". */
@Composable
private fun PerfilNovo(aoCriar: (String) -> Unit) {
    var nome by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = nome,
        onValueChange = { nome = it.take(TAMANHO_DO_NOME) },
        modifier = Modifier.fillMaxWidth().testTag(TAG_NOME_DO_PERFIL),
        label = { Text(stringResource(R.string.perfil_nome_novo)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { aoCriar(nome) }),
    )
    BotaoXadrezBruxo(stringResource(R.string.perfil_criar), { aoCriar(nome) }, Modifier.fillMaxWidth())
}

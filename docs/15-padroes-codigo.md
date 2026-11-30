# 15 — Padrões de código

Versão 0.1 — 04/11/2026. Vale para todo código Kotlin do XadrezBruxo. As ferramentas verificam o que for automatizável: ktlint (formatação), detekt (complexidade, nomes, KDoc) e Android Lint (i18n, segurança). O resto é checado na revisão (skill `revisao-arquitetura`).

Arquivo de exemplo que segue todas as regras: [`docs/exemplos/ExemploPadrao.kt`](exemplos/ExemploPadrao.kt).

## 1. Princípios
1. **Ler é mais importante que escrever.** Código claro vence código curto ou "esperto".
2. **Domínio puro e determinístico.** `:core:regras` e `:core:personalidade` não conhecem Android, relógio do sistema nem aleatoriedade sem semente.
3. **Imutável por padrão.** Estado novo é uma cópia, nunca uma mutação.
4. **Uma responsabilidade por classe e por função.** Se o nome precisa de "e", divida.
5. **Nenhum número mágico de jogo no código.** Balanceamento em `balanceamento.json`; sotaques, temperamentos e elenco nos catálogos; falas no banco de falas.
6. **Jogabilidade é requisito.** Ver o checklist da seção 13.

## 2. Idioma e nomes
- **Domínio em português do Brasil**, sem acento nem cedilha nos identificadores: `Peca`, `Lance`, `Posicao`, `confianca`, `calcularLancesLegais`. Os acentos ficam nos comentários, no KDoc, nas strings e nos docs.
- **Termos de framework no original:** `ViewModel`, `Repository`, `UiState`, `Composable`, `Flow`.
- **Classes e tipos:** `PascalCase`, substantivos (`GeradorDeLances`, `SeletorDeFala`).
- **Funções:** `camelCase`, verbo no infinitivo (`aplicarLance`, `decidirObediencia`).
- **Booleanos:** pergunta de sim/não (`estaEmXeque`, `podeRocar`, `temLanceLegal`).
- **Constantes:** `UPPER_SNAKE_CASE` só para constantes de verdade (`const val CASAS_POR_LADO = 8`).
- **Pacotes:** `io.github.alessandrosmarques.xadrezbruxo.<modulo>.<area>`. Módulos `:core:x` usam `...xadrezbruxo.x` (ex.: `...regras.geracao`, `...ui.tema`); módulos `:feature:x` usam `...xadrezbruxo.feature.x` (ex.: `...feature.partida.ui`). O `namespace` Android de cada módulo é o pacote base dele.
- **Ids de dados** (catálogos, falas, personagens) em kebab-case sem acento: `cavalo-g1`, `orgulhoso-desconfiado`, `gaucho.recusa.003`.
- Evite abreviações, exceto as consagradas: `fen`, `pgn`, `san`, `uci`, `cpl`, `xp`, `id`.

## 3. Organização
- **Por funcionalidade dentro do módulo**, não por tipo técnico. Em `:core:regras`: `modelo/`, `geracao/`, `fim/`, `notacao/`, `taticas/`.
- Em `:feature:*`: `ui/` (Composables), `estado/` (`UiState`, `Intent`, `Evento`), `PartidaViewModel.kt` na raiz do pacote.
- **As pastas omitem o pacote raiz** (convenção do Kotlin): o pacote `io.github.alessandrosmarques.xadrezbruxo.regras.geracao` fica em `src/main/kotlin/regras/geracao/`. O detekt verifica (`InvalidPackageDeclaration` com `rootPackage`).
- Um arquivo por classe pública. Funções de extensão pequenas e relacionadas podem dividir um arquivo (`ExtensoesCasa.kt`).
- Visibilidade mínima: `internal` por padrão dentro do módulo; `public` só no que é API do módulo.

## 4. Comentários e KDoc
**KDoc obrigatório** em toda classe, interface e função pública (o detekt verifica). Ele diz *o que* a API garante, não *como* faz.

```kotlin
/**
 * Decide se a peça aceita ser movida neste lance.
 *
 * A decisão é determinística por peça, ply e semente: tocar na mesma peça de novo
 * dá o mesmo resultado (RF-25). Nunca recusa quando a peça é obrigada (ADR-004).
 *
 * @param personagem peça tocada, com a confiança efetiva já calculada.
 * @param obrigada `true` se a peça tem o único lance legal, é a única com lances
 *   ou é a única que tira o rei do xeque.
 * @return [Obediencia.Obedece], [Obediencia.Reclama] ou [Obediencia.Recusa].
 */
fun decidirObediencia(personagem: Personagem, obrigada: Boolean, contexto: ContextoLance): Obediencia
```

**Comentário no meio do código** só para explicar o **porquê**:
- regra da FIDE, citando o artigo das Leis do Xadrez: `// FIDE 3.8.2: o rei não pode rocar saindo de xeque`;
- regra de personalidade, citando o doc ou o ADR: `// doc 05 §2.2: a moral pondera pela liderança`;
- contorno técnico, decisão de desempenho ou de segurança;
- caso de borda não óbvio: `// en passant que expõe o rei na horizontal é ilegal`.

**Não comente o óbvio** (`// incrementa i`) nem deixe código comentado: o Git guarda o histórico.

**Pendências:** `TODO(passo-NN): descrição`, apontando o passo do [plano](14-plano-v1.md) que vai resolvê-las. `FIXME` não entra na `main`.

## 5. Tipos, imutabilidade e nulos
- `data class` com `val` para estado. Coleções expostas como `List`/`Map` (somente leitura).
- **`@JvmInline value class`** para dar tipo a primitivos do domínio: `Casa(indice)`, `Confianca(valor)`, `Xp(valor)`. Isso evita trocar uma casa por uma confiança sem perceber.
- **`sealed interface`** para alternativas fechadas: `Obediencia`, `ResultadoPartida`, `ErroFen`. Use `when` exaustivo, sem `else`.
- `enum class` só para conjuntos fixos sem dados variáveis (`Cor`, `TipoPeca`).
- **Proibido `!!`.** Trate o nulo, use `requireNotNull` com mensagem ou mude o tipo.
- Valide na fronteira (`init { require(valor in 0..100) { "..." } }`); dentro do domínio, confie nos tipos.

## 6. Erros
- **Erro esperado é resultado, não exceção.** FEN inválido, PGN malformado e JSON de falas com erro retornam `Resultado<T, E>` (`regras/Resultado.kt`: `Sucesso`/`Falha`) com um `sealed interface` de erro (ex.: `ErroFen`) que traz a mensagem para quem vai corrigir. Para encadear etapas: `val x = etapa().ouSenao { return it }`.
- **Exceção é bug:** uma condição impossível usa `error("...")` ou `check(...)`, e o teste precisa pegá-la.
- Nunca capture `Exception`/`Throwable` genéricos, exceto na fronteira com o sistema (processo do Stockfish, leitura de arquivo). Nesse caso, registre o erro e converta-o num erro tipado.
- **Nada falha para o jogador sem explicação.** Arquivo de áudio ausente cai para só texto. Se o motor cair, ele reinicia, e a tela mostra "pensando…" sem travar.

## 7. Coroutines e Flow
- **Dispatchers injetados** pelo construtor, nunca `Dispatchers.IO` direto na classe: só os módulos do Hilt escolhem o dispatcher de verdade (ex.: `ModuloMotor`), e os testes passam um `StandardTestDispatcher`.
- Concorrência estruturada: `viewModelScope` ou escopo injetado; **proibido `GlobalScope`**.
- Trabalho cancelável (análise do motor, CPL) verifica `ensureActive()` e trata `CancellationException` sem engoli-la.
- UI recebe `StateFlow<UiState>` (estado) e `Channel`/`SharedFlow` só para eventos únicos (navegação, vibração).
- O domínio puro **não usa coroutines**: ele é síncrono e rápido, e quem chama decide a thread.

## 8. Compose
- Composables **sem estado** (state hoisting): recebem o estado e devolvem `onAlgo: () -> Unit`. O estado fica no ViewModel.
- `modifier: Modifier = Modifier` é o primeiro parâmetro opcional.
- Nenhum texto fixo: `stringResource(R.string...)`. Falas vêm do banco de falas.
- Cores, tipografia e medidas do tema (`XadrezBruxoTheme`), conforme o [doc 13](13-identidade-visual.md); nada de `Color(0xFF...)` solto.
- `@Preview` para cada componente visual, com estados extremos (peça recusando, sabedoria 5, tabuleiro girado).
- Desenho do tabuleiro e das peças em `Canvas`/`DrawScope`, com `remember` para `Path` caros. Nada de alocar em cada quadro.

## 9. Determinismo
- **Aleatoriedade só por `Random(semente)`**, com a semente vinda do `EstadoPartida`. Proibido `Random.Default`, `Math.random()` e `UUID.randomUUID()` no domínio.
- **Tempo por interface** (`Relogio`), nunca `System.currentTimeMillis()` no domínio.
- **Ordem estável:** iterar sobre `Map`/`Set` só com ordem definida, como `LinkedHashMap` ou uma lista ordenada.
- Desfazer recalcula a partir do histórico (doc 04), sem "subtrair deltas".

## 10. Dados de jogo
- `balanceamento.json`, `sotaques.json`, `temperamentos.json`, `elenco.json` e as falas são lidos por carregadores tipados (kotlinx.serialization), com validação e mensagem de erro clara. O `balanceamento.json` fica em `core/dominio/src/main/resources/` e é lido pelo `CarregadorDeBalanceamento` (passo 32: níveis da IA; passo 34: `cpl`; passo 36: `personalidade`, com os números do doc 05). Campo desconhecido é erro, não é ignorado. As regras de faixa ficam nos tipos (`init` com `exigir`, mensagem começando pelo caminho do campo), e o carregador as devolve como `ErroBalanceamento.ForaDaFaixa`. Os catálogos (`sotaques.json`, `temperamentos.json`, `elenco.json`) ficam em `core/personalidade/src/main/resources/catalogo/` e são lidos pelo `CarregadorDeCatalogos` (passo 37), que confere as referências do elenco aos catálogos (ADR-008).
- Toda referência entre dados usa id; o CI valida que todo id referenciado existe (ADR-007, ADR-008).
- Texto de interface vai em `strings.xml`. Texto de jogo (falas, nomes de catálogo) vai nos JSON por idioma.

## 11. Testes
- **Nome descreve o comportamento.** Testes JVM: `` `deve recusar quando confianca efetiva abaixo de 20` ``. Testes instrumentados, que não aceitam espaço: `deveMostrarBalaoQuandoPecaRecusa`.
- Estrutura **Dado / Quando / Então**, com uma linha em branco entre os blocos e um comportamento por teste.
- Posições por FEN, com comentário que diz o que a posição testa.
- Semente fixa em todo teste de personalidade e de fala.
- Cobertura mínima (Kover): **80 %** em `:core:regras` e `:core:personalidade`. O resto não tem meta, mas todo caso de uso e ViewModel tem teste.
- Teste que falha às vezes é bug: corrija ou remova; nunca use `@Ignore` sem `TODO(passo-NN)`.
- **Utilitários em `:core:testes`** (todo módulo já recebe em `testImplementation` pelo plugin de convenção):
  - `Sementes.aleatorio()` / `Sementes.varias(n)`: geradores com semente fixa;
  - `posicao { peca('K', "e1"); … }`: monta a posição peça a peça e devolve o FEN; `PosicoesConhecidas` tem a inicial e as de perft;
  - `ExtensaoDispatcherPrincipal`: troca o `Dispatchers.Main` por um `TestDispatcher` em testes de `ViewModel` (`@JvmField @RegisterExtension`, depois `runTest(principal.dispatcher)`).
- **Dublês do domínio** ficam nos *test fixtures* do `:core:dominio` (`RepositorioEmMemoria`): `testImplementation(testFixtures(project(":core:dominio")))`.
- **Teste com corpo de expressão precisa devolver `Unit`.** O JUnit 5 ignora, sem aviso, o método `@Test` que devolve outro tipo, e `= runBlocking { … x shouldBe y }` devolve o valor da última asserção. Use `runBlocking<Unit> { … }` (o `runTest` já devolve `Unit`). Achado no passo 31: dos 16 testes do `ClienteUciTest`, só 1 rodava.
- **Regex que roda no Android:** escape sempre `]` e `}` (`\]`, `\}`). A JVM aceita a chave solta, o ICU do Android não, e o erro só aparece no aparelho (passo 28).
- **Modelos por camada:** JVM puro em `core/testes/src/test/`, `ViewModel` em `feature/partida/src/test/.../ExemploViewModelTest.kt`, tela Compose (Robolectric, JUnit 4) em `feature/menu/src/test/.../TelaMenuTest.kt`.

## 12. Formatação e análise estática
- **ktlint** (estilo `ktlint_official`), configurado no [`.editorconfig`](../.editorconfig): 4 espaços, linha de até 120 colunas, vírgula final em listas de várias linhas, sem `import` com `*`.
- **detekt** em [`config/detekt/detekt.yml`](../config/detekt/detekt.yml), por cima da configuração padrão. Rode `detekt` (todos os módulos) e `detektMain` (módulos JVM, com análise de tipos, necessária para regras como a do `!!`). Nos módulos Android, o detekt 1.23 ainda não faz análise de tipos com o AGP 9, então o `!!` ali é conferido na revisão até a atualização para o detekt 2.

  | Limite | Valor |
  |---|---|
  | Tamanho de função | 40 linhas |
  | Complexidade ciclomática | 12 |
  | Aninhamento | 4 níveis |
  | Parâmetros | 6 por função, 8 por construtor |
  | Números mágicos | proibidos fora de constantes e testes |
  | KDoc | obrigatório no que é público |

- Arquivos de texto em UTF-8 com quebra de linha LF; scripts `.ps1`/`.bat` em CRLF ([`.gitattributes`](../.gitattributes)).
- **Nenhum aviso é desligado para passar no CI.** Uma exceção legítima usa `@Suppress("Regra")` com um comentário do porquê.

## 13. Checklist de jogabilidade (revisão de toda tela ou mecânica)
- [ ] **Resposta imediata:** o toque responde em menos de 100 ms (destaque, vibração), mesmo que o motor ainda esteja pensando.
- [ ] **Animações curtas** (≤ 250 ms), que podem ser reduzidas nas configurações.
- [ ] **A UI nunca trava:** motor, CPL e banco de dados ficam fora da thread principal.
- [ ] **Toda recusa é explicada:** balão da peça e aviso "insista ou escolha outra peça". O jogador nunca fica sem saber o que fazer.
- [ ] **O jogador nunca é punido por um toque errado:** toque inválido não faz nada nem mostra erro.
- [ ] **A personalidade se lê sem números:** o rosto mostra o humor; os números ficam no painel (Q5).
- [ ] **O texto cabe no balão** (duas linhas) e some sozinho num tempo proporcional ao tamanho.
- [ ] **Funciona sem som** (áudio desligado ou aparelho no silencioso).
- [ ] **As regras FIDE nunca mudam:** a personalidade só fala, dá dica ou recusa.

## 14. Commits e PRs
- Conventional Commits em pt-BR: `feat(regras): gerar lances do cavalo`, `fix(partida): balão sobreposto na recusa`, `docs: guia de código`, `test(personalidade): obediência forçada`.
- Um PR por passo do plano (ou parte dele), com o número do passo no título e o checklist de revisão marcado.
- Commit e push só com pedido do responsável (`CLAUDE.md`).

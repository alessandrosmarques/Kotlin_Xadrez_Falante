# 04 — Arquitetura

## Visão geral
- **Linguagem/UI**: Kotlin, Jetpack Compose (Material 3), tabuleiro desenhado em `Canvas` do Compose.
- **Padrão**: Clean Architecture em camadas + MVVM com fluxo unidirecional (UDF): `ViewModel` expõe `StateFlow<UiState>` e recebe `Intent`s.
- **DI**: Hilt. **Assíncrono**: Coroutines + Flow. **Persistência**: Room + DataStore. **Serialização**: kotlinx.serialization (banco de frases JSON, estado salvo).
- **Motor**: Stockfish compilado com o NDK como **executável** nativo, empacotado como `libstockfish.so` em `jniLibs` (para o Android extraí-lo em `nativeLibraryDir`, onde pode ser executado) e controlado por UCI via `ProcessBuilder`. Evita JNI e isola falhas do motor do processo do app.
- **Build**: Gradle Kotlin DSL, *version catalog* (`gradle/libs.versions.toml`), *convention plugins* em `build-logic/`.

## Módulos Gradle

```
:app                     ← Activity única (mantém a tela acesa com o jogo aberto), navegação (Navigation Compose), tema, Hilt
├── :feature:menu        ← menu inicial, nova partida, configurações, créditos
├── :feature:partida     ← tela do tabuleiro, balões de fala, resumo da partida
├── :feature:exercito    ← personagens, skins, renomear, reiniciar
├── :core:ui             ← componentes Compose, tema, desenho de peças/tabuleiro
├── :core:dominio        ← casos de uso (JogarLance, PedirDica, EncerrarPartida…), interfaces de repositório
├── :core:regras         ← Kotlin/JVM puro: Posicao (0x88, ADR-009), Lance, gerador de lances FIDE, FEN, PGN, detector de táticas
├── :core:personalidade  ← Kotlin/JVM puro: confiança, moral, recusa, sabedoria, XP (doc 05)
├── :core:motor          ← Android: processo Stockfish, cliente UCI, níveis de ELO, análise MultiPV
├── :core:dialogo        ← Android: banco de frases, seleção de fala, reprodutor de fala
├── :core:dados          ← Android: Room (perfis, personagens, partidas), DataStore (configurações)
├── :core:testes         ← Kotlin/JVM puro, só em testImplementation: semente fixa, posições por FEN, dispatcher de teste
├── :benchmark           ← com.android.test: Macrobenchmark e Baseline Profile no aparelho, fora do CI
└── :e2e                 ← com.android.test: testes de ponta a ponta com UiAutomator (matar o processo e retomar), fora do CI
```

Regras de dependência (verificadas no CI):
- `:feature:*` → `:core:dominio`, `:core:ui`. Nunca uma `feature` depende de outra.
- `:core:dominio` → `:core:regras`, `:core:personalidade` (só interfaces para motor, diálogo e dados).
- `:core:personalidade` → `:core:regras` (desde o passo 36: tipos de peça e, nos passos 38 a 41, posições e lances). Os dois são Kotlin/JVM puros.
- `:core:regras` e `:core:personalidade` **não dependem de nada do Android** (testes rápidos na JVM, reaproveitáveis).
- `:core:motor`, `:core:dialogo`, `:core:dados` implementam as interfaces do `:core:dominio`. O motor implementa o `AdversarioIa` (`AdversarioStockfish`, passo 33) o `AnalisadorDeLances` (`AnalisadorStockfish`, passo 34) e o `MotorDeDicas` (`DicasStockfish`, passo 41, no processo da análise), ligados pelo Hilt em `ModuloMotor`; as features só conhecem as interfaces. O `:core:dialogo` implementa `Falas` (`SeletorDeFalas`, passo 48) no `ModuloDialogo`, com o banco dos assets, e, desde 08/12/2026, a voz do jogador ([ADR-012](adr/ADR-012-voz-do-jogador.md)): `GravacoesDoJogador` (`VozesEmArquivos`) e `GravadorDeVoz` (`GravadorAndroid`, com a permissão `RECORD_AUDIO` no manifesto do módulo), usados pela tela da voz no `:feature:exercito`. O caso de uso `PedirDica` (passo 41) é montado no `:app` (`ModuloBalanceamento`), com o motor, o balanceamento e os catálogos.

A tarefa Gradle `verificarArquitetura` (em `build-logic/convention/src/main/kotlin/Arquitetura.kt`, aplicada a todo módulo pelos plugins de convenção e ligada ao `check`) falha o build quando:
- uma `:feature:*` depende de módulo fora de `:core:dominio` e `:core:ui`;
- um `:core:*` depende de uma `feature`, ou qualquer módulo depende de `:app` (exceto a configuração `testedApks` do `:benchmark` e do `:e2e`, que instalam o app para controlá-lo sem usar código dele);
- `:core:testes` aparece numa configuração que não é de teste (ele entra em qualquer módulo, mas só em `testImplementation` e afins);
- um módulo puro (`:core:regras`, `:core:personalidade`, `:core:dominio`, `:core:testes`) aplica plugin Android, depende de módulo não puro ou de biblioteca dos grupos `androidx`, `android`, `com.android` ou `com.google.android`.

Vale para todas as configurações, inclusive as de teste; as de ferramentas (detekt, ktlint, Kover) ficam de fora. Nova regra = novo caso em `violacoesDeArquitetura`.

## Por que um gerador de lances próprio se o Stockfish já sabe as regras?
O Stockfish só responde a comandos UCI; o app precisa, a cada toque, de lances legais, detecção de xeque, PGN, SAN, e da análise “o que esta peça enxerga”. Ter `:core:regras` em Kotlin puro dá resposta instantânea na UI, testes perft e independência do motor. O Stockfish fica para avaliação e jogadas da IA.

## Fluxo de um lance do jogador

```mermaid
sequenceDiagram
    participant UI as PartidaScreen
    participant VM as PartidaViewModel
    participant UC as JogarLance (domínio)
    participant P as :core:personalidade
    participant R as :core:regras
    participant M as :core:motor
    participant D as :core:dialogo
    UI->>VM: tocou peça (casa)
    VM->>R: lances legais da peça
    VM->>P: decidirObediencia(peça, posição, semente, ply)
    alt recusa
        P-->>VM: Recusa(motivo)
        VM->>D: fala(recusa)
        VM-->>UI: peça bloqueada neste lance
    else obedece (ou reclama)
        VM->>M: dica filtrada pela sabedoria (assíncrono)
        M-->>VM: dica
        VM->>D: fala(dica / reclamação)
        UI->>VM: escolheu destino
        VM->>UC: executar(lance)
        UC->>R: aplicar lance
        UC->>M: avaliar (CPL do lance)
        UC->>P: aplicar eventos (qualidade, conselho, sacrifício, XP)
        UC->>D: fala(captura/xeque/…)
        UC-->>VM: novo estado (posição + personalidade)
    end
```

## Estado e persistência
- Personalidade da partida (passo 42): `PersonalidadeDaPartida` (lados com o exército do começo e os registros) e `PersonalidadeEmJogo` (estado pelo histórico, toque na peça, exército a guardar), no `:core:dominio`; o `PartidaViewModel` usa pela `PersonalidadeDaTela`.
- `EstadoPartida` (imutável): posição (FEN), histórico de lances, semente, relógio, estado de personalidade da partida, eventos pendentes.
- A cada lance o domínio grava a partida e os deltas de personagens numa **transação Room** (RNF-10).
- Desfazer = recalcular a partir do histórico (determinismo, RNF-12), não “subtrair deltas”.
- Implementado no passo 24 em `core/dominio/.../dominio/partida/`: `EstadoPartida` (posição inicial, lances, semente, resultado; posições, xeque e empates disponíveis derivados), `ResultadoPartida`/`MotivoEmpate` e os casos de uso `JogarLance` (legalidade e fim automático pelo `Arbitro`; aceita também UCI), `DesfazerLance` (recalcula do histórico e reabre a partida) e `EncerrarPartida` (abandono, empate combinado, empate pedido só quando a regra permite). Erros esperados em `ErroPartida`.
- Na tela, `PartidaViewModel` (`:feature:partida`) recebe `PartidaIntent`, chama os casos de uso e expõe `StateFlow<PartidaUiState>`; não tem regra de xadrez. O ViewModel é `@HiltViewModel` e recebe `RepositorioDePartidas` e `RelogioMonotonico` por injeção.
- Relógio (passo 25, RF-06): `ControleDeTempo` (sem relógio, 5+3, 10+5, 15+10) e `Relogio` imutável no domínio. O relógio não lê a hora: cada operação recebe o instante, e o `PartidaViewModel` passa um relógio monotônico (`SystemClock.elapsedRealtime`, trocado pelo tempo virtual nos testes). Só corre com a tela visível e a partida em andamento; desfazer não devolve tempo. Queda da bandeira: `EncerrarPartida` com `Encerramento.TempoEsgotado`, que vira empate quando o outro lado não pode dar mate (`Arbitro.podeDarMate`, FIDE 6.9).
- Salvar e retomar (passo 27, RF-07): a partida vem do `RepositorioDePartidas` (interface no domínio, Room em `:core:dados`) e é gravada a cada lance, fim e pausa, em segundo plano e em ordem (um `Mutex`). O `SavedStateHandle` guarda só o id da partida: se o sistema mata o processo, a tela recriada relê a mesma partida do banco. `RetomarPartida` refaz o `EstadoPartida` jogando os lances gravados pelo `JogarLance` (confere a legalidade e recalcula o fim); desistência, empate combinado ou pedido e tempo vêm do resultado gravado (`ResultadoPartida.codigo`); o ritmo, do `ControleDeTempo.codigo` (passo 29.1). Mudanças de esquema passam por migração testada (doc 08). O menu observa `existeEmAndamento()` (Flow do Room) para mostrar "Continuar partida".
- Histórico e PGN (passo 28): `TelaHistorico` e `HistoricoViewModel` em `:feature:menu` listam `RepositorioDePartidas.listar()` e montam o PGN com `ExportarPgn` (domínio); o arquivo sai pelo Sharesheet via `FileProvider` (pasta `cache/pgn/`), sem permissão de armazenamento nem de internet.
- Dublês de teste do domínio (como `RepositorioEmMemoria`) ficam nos *test fixtures* do `:core:dominio` (`testImplementation(testFixtures(project(":core:dominio")))`).
- Argumentos da rota da partida (`RotaPartida` no `:app`): `controleDeTempo`, `girarACadaLance` e `continuar`, lidos pelo ViewModel no `SavedStateHandle` pelas constantes `ARGUMENTO_*` do `:feature:partida` (um teste no `:app` confere os nomes).

## Concorrência
- Motor: dois processos do Stockfish, cada um com seu `ClienteUci` (`Mutex`/fila de comandos): um para o jogo (o adversário) e outro para a análise dos lances (CPL, dicas), que roda em paralelo sem atrasar a IA ([ADR-011](adr/ADR-011-processo-de-analise.md)). As análises são canceláveis (`stop` UCI): desfazer, sair de vista ou, no futuro, tocar outra peça.
- Balões: a `FilaDeBaloes` mostra uma fala por vez, e a de prioridade maior passa à frente (recusa > alerta > dica > comentário). O TTS fica para depois da v1 (ADR-007).

## Tecnologias e versões
Versões exatas em `gradle/libs.versions.toml` (passo 4, 04/11/2026): Gradle 9.8.2, AGP 9.5.0, Kotlin 2.4.21, KSP 2.3.13, Compose BOM 2026.09.00, Hilt 2.60.1, Room 2.8.5, JUnit 6.1.3. `compileSdk` 37.2 (exigido pelo Compose BOM), `targetSdk` 36, `minSdk` 26. Bytecode Java 17, compilado com o JBR 21 do Android Studio. O AGP 9 compila Kotlin nos módulos Android sem o plugin `kotlin-android`. `:core:dominio` é Kotlin/JVM puro, como `:core:regras` e `:core:personalidade`.

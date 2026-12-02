# CLAUDE.md — XadrezBruxo

Jogo de xadrez Android (Kotlin + Compose) com peças que têm personalidade. **Fase atual: marco M6 (qualidade e lançamento; Etapa 7, passos 57–60) — Etapas 0–6 concluídas (testes com pessoas dos passos 43 e 52 feitos em 28/11/2026; capturas das skins aprovadas em 21/11/2026); o passo 56 trouxe as skins Clássica e Bruxaria (por peça ou para o exército inteiro, banco v7), nas cores padrão do jogo, com a arte em GPLv3 (Q2); o tabuleiro fica só no tema Papel; o passo 57 está concluído: acessibilidade (leitor de tela no tabuleiro, contraste AA, fonte grande, checagens ATF no emulador) e playtest com 5 pessoas em 01/12/2026 (kit e relatório em `docs/playtest/`), cujo ajuste foi chamar as peças pelo tipo; o passo 58 está concluído (R8, Baseline Profile, StrictMode e LeakCanary no debug; metas do doc 03 medidas no emulador e no moto g54, doc 09); o passo 59 está concluído (revisão final sem bloqueantes, regressão no emulador e [manual do jogador](docs/manual-do-jogador.md)); falta o passo 60 (publicação) (ver Andamento no plano)** ([docs/11-roadmap.md](docs/11-roadmap.md)).

## Leia antes de trabalhar
- Índice e glossário: [docs/00-indice.md](docs/00-indice.md)
- Arquitetura e módulos: [docs/04-arquitetura.md](docs/04-arquitetura.md)
- Modelo de personalidade (fonte da verdade de confiança, recusa, sabedoria, XP): [docs/05-modelo-personalidade.md](docs/05-modelo-personalidade.md)
- Identidade visual: [docs/13-identidade-visual.md](docs/13-identidade-visual.md) — o wireframe `docs/visual/wireframe-tabuleiro.jpg` é a referência aprovada do visual (estilo cartum à mão, paleta, rostos das peças); UI e assets devem segui-lo.
- Padrões de código: [docs/15-padroes-codigo.md](docs/15-padroes-codigo.md) — nomes, KDoc, comentários do porquê, erros, coroutines, Compose, determinismo, testes e checklist de jogabilidade. Configurações em `.editorconfig` (ktlint) e `config/detekt/detekt.yml`.
- Plano da v1: [docs/14-plano-v1.md](docs/14-plano-v1.md) — 60 passos com critério de pronto; siga a ordem. Ao concluir um passo, atualize a seção **Andamento** do doc (é a fonte oficial do progresso). Quando o responsável pedir, liste as etapas e os passos, com o último concluído e o próximo.
- Personagens: cada peça se chama pelo próprio tipo (Rei, Dama, Torre, Bispo, Cavalo, Peão; decisão do playtest, passo 57), com apelido opcional na tela do exército; sotaque e temperamento são fixos por casa de origem. Sotaque e temperamento vêm de **catálogos independentes** (`sotaques.json`, `temperamentos.json`), referenciados por id no `elenco.json` (ADR-008, doc 05 §1.1–1.2). Item novo = entrada no catálogo, sem código. Os arquivos ficam em `core/personalidade/src/main/resources/catalogo/` (`CarregadorDeCatalogos`), e quem é cada peça no tabuleiro sai de `Identidades.aposLances` (o peão promovido mantém o personagem).
- Skins (passo 56): a skin muda só os enfeites sobre as mesmas formas e **as mesmas cores** do wireframe (peças brancas e pretas, tabuleiro padrão; decisão do responsável): `SkinPeca` e `montarDesenho(..., skin)` no `:core:ui`; `SkinDaPeca` no domínio, gravada por perfil no Room. Skin nova = um valor nos dois enums, os enfeites no `Montador` e o nome no `strings.xml` do `:core:ui`. Sem temas de tabuleiro na v1. A arte é código e segue a GPLv3 (Q2).
- Ícone do app (peão bruxo): gerado por `docs/visual/icone/gerar_icone.py` (fundo, frente e monocromático em `app/src/main/res/drawable/`); mudou o peão ou o chapéu, rode de novo e confira no emulador (doc 13, "Ícone do app").
- Falas: **sem voz na v1**. Toda fala tem `id` estável e áudio opcional em `audio/<idioma>/<id>.ogg` (ADR-007). O banco fica em `core/dialogo/src/main/assets/falas/<idioma>/<sotaque>.json`; o `LeitorDeFalas` o valida e o `BancoDeFalasTest` quebra o CI com a lista do que corrigir (doc 06).
- Decisões: [docs/adr/](docs/adr/)
- Papéis da equipe de agentes: [docs/12-equipe.md](docs/12-equipe.md)

## Regras invioláveis
1. **Regras FIDE nunca são alteradas.** A personalidade só decide falas, dicas e recusa; a recusa obriga a escolher outra peça ou insistir (a peça cede depois de 1 a 3 toques e perde confiança, doc 05 §2.5; a faixa não ensina a insistir, o jogador descobre) e nunca acontece quando a peça é obrigada (ADR-003, ADR-004).
2. `:core:regras` e `:core:personalidade` são **Kotlin/JVM puro**, sem Android, determinísticos com semente e cobertos por testes.
3. Números de balanceamento ficam em `balanceamento.json`, não espalhados no código.
4. Nenhum texto fixo no código: UI em `strings.xml`, falas no banco JSON (doc 06).
5. O app não pede permissão `INTERNET` e não coleta dados.
6. Tudo é GPLv3; dependências novas precisam ser compatíveis e justificadas.

## Convenções
- Português do Brasil em código de domínio, comentários, commits, UI e docs (`Tabuleiro`, `Lance`, `Peca`, `confianca`). Termos técnicos de framework seguem o original (`ViewModel`, `Repository`).
- Commits: Conventional Commits em pt-BR. Nada de commit/push sem pedido do responsável.
- Mudou comportamento, configuração ou comando? Atualize o doc correspondente, o README e este arquivo.

## Repositório
`github.com/alessandrosmarques/xadrezbruxo`, **privado até a v1**, branch `main`. Commits com o e-mail noreply do GitHub (configurado só neste repositório). Use PRs com o modelo de `.github/pull_request_template.md`. `agentes-xadrez/` fica fora do Git.

## Comandos
Projeto Gradle multi-módulo criado no passo 4 (Gradle 9.8.2, AGP 9.5, Kotlin 2.4, versões em `gradle/libs.versions.toml`, convenções em `build-logic/`). Verificação completa:
```powershell
.\gradlew.bat verificarArquitetura ktlintCheck detekt detektMain lint test verifyRoborazziDebug koverVerify assembleDebug
```
O CI (`.github/workflows/ci.yml`, JDK 21) roda o mesmo comando em todo PR e push na `main`. Rode o Gradle com JDK 21: o detekt 1.23 não funciona no JDK 25.
Stockfish 15.1 sem NNUE (ADR-010): `.\third_party\stockfish\build.ps1 -Instalar` compila as três ABIs com o NDK e instala em `core/motor/src/main/jniLibs` (versionado, com `third_party/stockfish/SHA256SUMS` conferido no build). O motor só executa do `nativeLibraryDir`; o `ClienteUci` (`motor.uci`) conversa com ele (fila, prazos, `stop`, reinício; doc 07 §3). Na JVM o cliente é testado contra o dublê `StockfishFalso`; no emulador, com o motor real: `.\gradlew.bat :core:motor:connectedDebugAndroidTest`. Níveis da IA no `balanceamento.json` (`core/dominio/src/main/resources/`, doc 07 §4); o mini-torneio entre eles só roda com `torneio=true` (doc 09). Mudou número da personalidade? Rode `.\gradlew.bat :core:dominio:simularBalanceamento` (relatório em `core/dominio/build/simulacao/`, doc 05 §2.6) e sincronize a habilidade do Copilot Studio. As telas falam com o motor só pelas interfaces do domínio: `AdversarioIa` (lance da IA), `AnalisadorDeLances` (CPL) e `MotorDeDicas` (dicas, passo 41), implementadas no `ModuloMotor` com dois processos, um de jogo e um de análise, que serve ao CPL e às dicas (ADR-011), cada um com 1 thread e 16 MB de hash (medido no passo 35, doc 07 §6). As falas também: interface `Falas` (`dominio.fala`), implementada pelo `SeletorDeFalas` do `:core:dialogo` (`ModuloDialogo`). Nos testes, `AdversarioFalso`, `AnalisadorFalso`, `MotorDeDicasFalso`, `pedirDicaDeTeste()` e `FalasDeTeste` dos test fixtures do `:core:dominio`.
Mais comandos na skill [`android-build-teste`](.claude/skills/android-build-teste/SKILL.md).
Acessibilidade (passo 57): checagens do Accessibility Scanner (ATF) em testes instrumentados das telas, só no emulador (`.\gradlew.bat :feature:menu:connectedDebugAndroidTest :feature:partida:connectedDebugAndroidTest :feature:exercito:connectedDebugAndroidTest`, também com a fonte em 2.0; doc 09); texto colorido só com `OuroTexto`/`VerdeTexto`/`VermelhoTexto` (`ContrasteTest`); na tela da partida, que não rola, áreas de texto novas vão dentro de `FonteLimitada`.
Testes: utilitários em `:core:testes` (só `testImplementation`), telas Compose com Robolectric na JVM; modelos por camada no doc 15 §11. Macrobenchmark e Baseline Profile no módulo `:benchmark` e testes de ponta a ponta no `:e2e` (UiAutomator), à mão com o emulador ligado (`.\gradlew.bat :benchmark:connectedBenchmarkReleaseAndroidTest`, `.\gradlew.bat :app:generateBaselineProfile`, `.\gradlew.bat :e2e:connectedDebugAndroidTest`; com o celular também conectado, fixe `$env:ANDROID_SERIAL`, porque o benchmark desinstala o app no fim), fora do CI. Release com R8 (`app/proguard-rules.pro`); StrictMode e LeakCanary só no debug; o app lê o `balanceamento.json` e os catálogos dos assets, não do classpath (passo 58, doc 09). Configurações no DataStore (`RepositorioDeConfiguracoes`, passo 52; inclui "Balões de fala", que cala as peças; dublê `ConfiguracoesEmMemoria`). Partidas e o exército (confiança e XP, passo 42) gravados com Room em `:core:dados`, na mesma transação (esquema em `core/dados/schemas/`, doc 08). Mudou o esquema? Suba `VERSAO_DO_BANCO`, crie a migração em `Migracoes.kt` e o teste no `MigracoesTest` (nunca migração destrutiva); enum gravado usa código fixo, não o nome da constante; dublês do domínio nos test fixtures do `:core:dominio`.

## Skills do projeto
- `regras-xadrez-bruxo` — referência rápida do domínio.
- `android-build-teste` — build, testes, lint, emulador (PowerShell).
- `revisao-arquitetura` — checklist de revisão de PR.
- `identidade-visual` — guia do wireframe aprovado (paleta, traço, peças).
- `skill-creator` — criar e melhorar skills, com avaliações (Anthropic, Apache 2.0, `LICENSE.txt` na pasta), copiada sem mudança do commit `e4bb5d9` de `github.com/anthropics/skills` em 25/11/2026. Use para criar ou ajustar as skills do projeto. Os scripts de avaliação chamam o `claude -p` local (gastam uso da conta) e o visualizador sobe um servidor em 127.0.0.1; o `_kill_port` usa `lsof`, que não existe no Windows (falha calado). Para atualizar, compare com o repositório e copie de novo depois de ler o que mudou.
- `find-skills` — procurar skills no ecossistema `skills.sh` (Vercel, MIT; `LICENSE.txt` copiado da raiz do repositório), copiada sem mudança do commit `57217cf` de `github.com/vercel-labs/skills` em 25/11/2026. **Neste projeto ela só pesquisa e recomenda:** nunca rode `npx skills add` (nem com `-g -y`, como a skill sugere) sem aprovação do responsável; para instalar, clone numa pasta temporária, leia tudo e copie para `.claude/skills/`, como foi feito com esta e com a `skill-creator`, e registre aqui a origem, o commit e a data.
- `security-audit` — revisão de segurança da Cloudflare (MIT), copiada sem mudança do commit `c1c8a8c` de `github.com/cloudflare/security-audit-skill` em 17/11/2026. Por padrão só orienta (revisões focadas: processo do Stockfish, leitura de PGN, `FileProvider`, backup, CI). A auditoria completa (6 fases, muitos subagentes) só quando o responsável pedir. Os validadores `.cjs` exigem `O_NOFOLLOW`, que o Windows não tem: aqui eles recusam todo arquivo, e a auditoria completa só fecha no Linux ou WSL. Para atualizar, compare com o repositório e copie de novo depois de ler o que mudou.

## Subagentes
O agente principal faz a maior parte do trabalho e só delega quando vale a pena (revisão no fim de cada marco, frentes independentes em paralelo, pesquisas amplas). Os 12 papéis estão em `.claude/agents/`, cada um com as suas skills; ver [docs/12-equipe.md](docs/12-equipe.md). O kit em `agentes-xadrez/` é de outro escopo e não é usado.

## Ambiente
Configurado em 03/11/2026: JDK 21 em `JAVA_HOME` (desde 05/11/2026 `C:\Program Files\Android\openjdk\jdk-21.0.8`; o JBR do Studio novo é 25), `ANDROID_HOME`, NDK 30.0.16248370, CMake 4.1.2, cmdline-tools, AVD `Pixel_7`. Detalhes no README.

## Copilot Studio
`copilot-studio/narrador-xadrez-bruxo/` — habilidade que narra uma partida PGN aplicando o modelo de personalidade. O script `scripts/xadrez.py` é um gerador de lances FIDE em Python (stdlib) validado por perft; `scripts/narrar.py` aplica o doc 05 com qualidade de lance estimada por material. Se o doc 05 mudar, atualize `scripts/personalidade.py` e o `assets/balanceamento.json` da habilidade e recrie o `.zip` (instruções no README).

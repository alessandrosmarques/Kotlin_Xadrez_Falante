# XadrezBruxo

Jogo de xadrez para Android em que as peças são personagens: falam com o jogador (com sotaques), dão dicas, confiam ou desconfiam de quem as comanda — podendo até se recusar a mover — e ficam mais sábias a cada partida. As regras do tabuleiro seguem 100% a FIDE.

**Status:** fase de documentação técnica. Ainda não há código do app.

- Kotlin + Jetpack Compose, Android 8.0+ (API 26)
- IA offline com Stockfish (níveis por ELO)
- Modos do MVP: contra a IA e 2 jogadores no mesmo aparelho
- Falas em balões a partir de um banco JSON. Cada fala tem um id que aponta para um áudio opcional (liga/desliga no jogo). A v1 sai sem voz.
- Gratuito, sem anúncios, código aberto sob **GPLv3**

## Documentação
Comece por [docs/00-indice.md](docs/00-indice.md). Destaques:
- [Requisitos funcionais](docs/02-requisitos-funcionais.md) e [não funcionais](docs/03-requisitos-nao-funcionais.md)
- [Arquitetura](docs/04-arquitetura.md)
- [Modelo de personalidade](docs/05-modelo-personalidade.md) — confiança, moral, recusa, sabedoria e XP
- [Roadmap](docs/11-roadmap.md), [plano da v1 em 60 passos](docs/14-plano-v1.md) e [equipe](docs/12-equipe.md)
- [Padrões de código](docs/15-padroes-codigo.md)
- [Identidade visual](docs/13-identidade-visual.md) — wireframe aprovado em `docs/visual/wireframe-tabuleiro.jpg` (regerar com `.\docs\visual\renderizar.ps1`)
- [ADRs](docs/adr/) e [riscos](docs/riscos-questoes-abertas.md)

## Preparar o ambiente (Windows, PowerShell)
Ambiente configurado nesta máquina em 03/11/2026:

| Item | Versão / local |
|---|---|
| `JAVA_HOME` (usuário) | JBR do Android Studio, JDK 21 (`C:\Program Files\Android\Android Studio\jbr`). Sobrepõe o JDK 11 definido para a máquina. |
| `ANDROID_HOME` (usuário) | `%LOCALAPPDATA%\Android\Sdk` |
| `Path` (usuário) | `platform-tools`, `emulator` e `cmdline-tools\latest\bin` do SDK |
| SDK | plataformas 34 e 36; build-tools 35–36.1; imagem de sistema 36 |
| Command-line tools | `cmdline-tools\latest` (sdkmanager, avdmanager) |
| NDK / CMake | 30.0.16248370 / 4.1.2 |
| Emulador | AVD `Pixel_7` (API 36) |
| GitHub CLI | `gh` 2.103.3 (winget) |

Para reproduzir em outra máquina:
1. **JDK 17+:** use o JBR do Android Studio.
   ```powershell
   [Environment]::SetEnvironmentVariable('JAVA_HOME', 'C:\Program Files\Android\Android Studio\jbr', 'User')
   ```
2. **ANDROID_HOME e Path:**
   ```powershell
   $sdk = "$env:LOCALAPPDATA\Android\Sdk"
   [Environment]::SetEnvironmentVariable('ANDROID_HOME', $sdk, 'User')
   $p = [Environment]::GetEnvironmentVariable('Path', 'User')
   [Environment]::SetEnvironmentVariable('Path', "$p;$sdk\platform-tools;$sdk\emulator;$sdk\cmdline-tools\latest\bin", 'User')
   ```
3. **Command-line tools:** pelo Android Studio (SDK Tools › *Android SDK Command-line Tools*) ou pelo zip oficial em developer.android.com/studio, extraído em `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest`.
4. **NDK e CMake:**
   ```powershell
   sdkmanager --install "ndk;30.0.16248370" "cmake;4.1.2"
   ```
5. **GitHub CLI:**
   ```powershell
   winget install --id GitHub.cli
   gh auth login
   ```
6. Reabra o terminal e confira: `java -version` (17+), `echo $env:ANDROID_HOME`, `adb version`, `sdkmanager --list_installed`, `gh --version`.

Comandos de build e teste ficam na skill [`.claude/skills/android-build-teste`](.claude/skills/android-build-teste/SKILL.md) e passam a valer a partir do marco M0.

## Estrutura
```
docs/                 documentação técnica e ADRs
docs/visual/          wireframe aprovado (JPG), fonte SVG/HTML e script de renderização
docs/exemplos/        arquivo Kotlin de referência do guia de código
config/detekt/        regras do detekt (ktlint em .editorconfig)
.claude/skills/       skills do projeto (domínio, build/teste, revisão, identidade visual)
.claude/agents/       subagentes por papel (ver docs/12-equipe.md)
copilot-studio/       habilidade equivalente para um agente do Copilot Studio
LICENSE               GPLv3
```

## Habilidade para o Copilot Studio
`copilot-studio/narrador-xadrez-bruxo/` é uma Agent Skill que faz, num agente do Copilot Studio, o trabalho central do jogo sobre um arquivo enviado: recebe uma partida em **PGN**, valida cada lance pelas regras FIDE e aplica o modelo de personalidade (confiança, moral, sabedoria e XP do [doc 05](docs/05-modelo-personalidade.md)), gerando um relatório narrado pelas peças. Sem o Stockfish, a qualidade do lance é estimada por material (heurística documentada no `SKILL.md`).

- Testar localmente:
  ```powershell
  python copilot-studio\narrador-xadrez-bruxo\scripts\perft.py
  python copilot-studio\narrador-xadrez-bruxo\scripts\narrar.py copilot-studio\narrador-xadrez-bruxo\assets\exemplo.pgn --saida copilot-studio\narrador-xadrez-bruxo\saida
  ```
- Recriar o `.zip` (use o `tar` do Windows, não o do Git Bash):
  ```powershell
  cd copilot-studio
  Remove-Item narrador-xadrez-bruxo.zip -ErrorAction SilentlyContinue
  & "$env:SystemRoot\System32\tar.exe" -a -c -f narrador-xadrez-bruxo.zip -C narrador-xadrez-bruxo SKILL.md scripts assets
  & "$env:SystemRoot\System32\tar.exe" -tf narrador-xadrez-bruxo.zip
  ```
- Substituir no agente: Copilot Studio › agente › *Skills* › remover a versão anterior de `narrador-xadrez-bruxo` › *Adicionar* › carregar o novo `.zip` › publicar o agente.

## Licença
GPLv3 — ver [LICENSE](LICENSE). O Stockfish é distribuído sob a mesma licença.

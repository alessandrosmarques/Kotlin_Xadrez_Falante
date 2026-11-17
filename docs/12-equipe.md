# 12 — Equipe (agentes)

Papéis da equipe de agentes. **Criados em 03/11/2026** como subagentes em `.claude/agents/`. Cada um carrega as skills da coluna "Skills" (campo `skills:` do arquivo).

**Modo de trabalho:** o agente principal (a sessão do Claude Code) faz a maior parte do desenvolvimento. Ele só delega quando vale a pena: revisão com olhar novo no fim de cada marco, frentes independentes em paralelo depois que as interfaces estiverem fechadas, ou pesquisas amplas. Os subagentes não conversam entre si; tudo volta para o agente principal.

O kit em `agentes-xadrez/` (15 papéis com orquestrador, multiplayer e backend) foi feito para outro escopo e **não é usado** neste projeto.

O responsável pelo produto (usuário) aprova escopo, balanceamento, commits, push e publicação.

| Papel | Agente | Responsabilidades | Saídas | Skills | Módulos |
|---|---|---|---|---|---|
| **Arquiteto** | `arquiteto` | Guardião dos ADRs e da separação de módulos; quebra marcos em tarefas; revisa PRs | tarefas, novos ADRs, revisões | `revisao-arquitetura`, `regras-xadrez-bruxo` | todos |
| **Dev Android/Compose** | `dev-android` | Telas, navegação, tabuleiro em Canvas, peças com rosto, animações, ViewModels | `:app`, `:feature:*`, `:core:ui` + testes | `identidade-visual`, `android-build-teste` | `:feature:*`, `:core:ui` |
| **Dev de domínio** | `dev-dominio` | Regras FIDE, detector de táticas, modelo de personalidade, casos de uso | `:core:regras`, `:core:personalidade`, `:core:dominio` + testes | `regras-xadrez-bruxo`, `android-build-teste` | `:core:regras`, `:core:personalidade`, `:core:dominio` |
| **Dev nativo / motor** | `dev-motor` | Build do Stockfish com NDK, cliente UCI, desempenho do motor | `third_party/stockfish`, `:core:motor` | `android-build-teste`, `regras-xadrez-bruxo` | `:core:motor` |
| **Dev de dados** | `dev-dados` | Room, DataStore, migrações, backup | `:core:dados` | `android-build-teste` | `:core:dados` |
| **Designer de jogo** | `designer-jogo` | Balanceamento de confiança/recusa/XP, simulações, `balanceamento.json` | propostas de ajuste com justificativa | `regras-xadrez-bruxo` | — |
| **Roteirista de diálogos** | `roteirista` | Falas por sotaque e situação, tom satírico, classificação indicativa | JSONs de falas validados | `regras-xadrez-bruxo`, `identidade-visual` | `:core:dialogo` (assets) |
| **Ilustrador** | `ilustrador` | Peças, skins, ícones, balões e telas no estilo do wireframe | SVG/HTML, JPG renderizado, VectorDrawable | `identidade-visual` | `docs/visual/`, recursos de `:core:ui` |
| **QA** | `qa` | Plano de testes, testes instrumentados, exploratórios no emulador, regressão | relatórios, testes automatizados, bugs | `android-build-teste`, `regras-xadrez-bruxo` | testes de todos |
| **DevOps / CI** | `devops` | Workflows, assinatura, releases, versão | `.github/workflows`, releases | `android-build-teste` | build |
| **Suporte técnico** | `suporte-tecnico` | Diagnóstico de ambiente (JDK, SDK, NDK, emulador, Gradle) | soluções, FAQ em `docs/suporte/` | `android-build-teste` | — |
| **Consultor técnico** | `consultor-tecnico` | Segunda opinião (desempenho, licenças, políticas da Play, segurança) | parecer escrito | `revisao-arquitetura`, `security-audit` | — |

## Regras de trabalho para os agentes
- Ler `CLAUDE.md` e o doc do seu módulo antes de começar.
- Um agente por módulo por vez para evitar conflitos (usar *worktrees* quando houver paralelismo).
- Toda mudança de comportamento atualiza a documentação correspondente.
- Nunca alterar regras FIDE; mudanças de balanceamento só via `balanceamento.json` com aprovação do designer de jogo e do responsável.

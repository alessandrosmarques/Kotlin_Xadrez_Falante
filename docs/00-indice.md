# Xadrez — Índice da documentação técnica

Versão 0.1 — 27/10/2026 — fase de levantamento de requisitos.

## Documentos

| # | Documento | Para quem |
|---|---|---|
| 01 | [Visão do produto](01-visao-produto.md) | Todos |
| 02 | [Requisitos funcionais](02-requisitos-funcionais.md) | Devs, QA, design de jogo |
| 03 | [Requisitos não funcionais](03-requisitos-nao-funcionais.md) | Devs, QA, DevOps |
| 04 | [Arquitetura](04-arquitetura.md) | Devs |
| 05 | [Modelo de personalidade](05-modelo-personalidade.md) | Design de jogo, devs do `:core:personalidade` |
| 06 | [Diálogos e voz](06-dialogos-voz.md) | Roteirista, devs do `:core:dialogo` |
| 07 | [Motor e IA](07-motor-ia.md) | Dev nativo, devs do `:core:motor` |
| 08 | [Dados e persistência](08-dados.md) | Devs do `:core:dados` |
| 09 | [Qualidade e CI](09-qualidade-ci.md) | QA, DevOps |
| 10 | [Publicação e licença](10-publicacao-licenca.md) | DevOps, responsável pelo produto |
| 11 | [Roadmap](11-roadmap.md) | Todos |
| 12 | [Equipe](12-equipe.md) | Arquiteto, responsável pelo produto |
| 13 | [Identidade visual e wireframe](13-identidade-visual.md) — imagem de referência aprovada em `visual/` | Design, devs de UI, artistas |
| 14 | [Plano da v1 em 60 passos](14-plano-v1.md) — passos, critérios de pronto e análise de suficiência | Todos |
| 15 | [Padrões de código](15-padroes-codigo.md) — nomes, KDoc, erros, coroutines, Compose, testes, jogabilidade | Devs, revisores |
| — | [Decisões de arquitetura (ADRs)](adr/) | Todos |
| — | [Manual do jogador](manual-do-jogador.md) — telas, confiança, recusa, sabedoria, exército e configurações (passo 59) | Jogadores, ficha da loja |
| — | [Tutorial de desenvolvimento (ABNT, PDF)](tutorial/README.md) — o desenvolvimento passo a passo no VS Code com o Claude Code, para reproduzir o projeto; gerado de `tutorial/conteudo/` | Estudantes, novos devs |
| — | [Livro: Construindo o Xadrez](livro/README.md) — curso do zero, em passos e etapas, com um PDF por etapa e o livro completo | Iniciantes, professores |
| — | [Riscos e questões abertas](riscos-questoes-abertas.md) | Todos |
| — | [Kit do playtest](playtest/README.md) — roteiro, ficha por pessoa e modelo do relatório (passo 57) | Responsável, `designer-jogo`, `qa` |

## Glossário

| Termo | Significado |
|---|---|
| **Exército** | As 16 peças de um jogador. Cada peça é um personagem único e persistente. |
| **Personagem** | Identidade de uma peça: nome, sotaque, skin, confiança e sabedoria. Identificado pela casa de origem (ex.: `cavalo-g1`). |
| **Confiança** | 0–100. Quanto a peça confia no jogador. Persistente entre partidas. |
| **Moral** | Média ponderada da confiança das peças vivas do exército. Contagia a confiança de cada peça. |
| **Confiança efetiva** | Confiança da peça misturada com a moral; é o valor usado nas decisões. |
| **Recusa** | A peça se nega a ser movida. O jogador continua na vez e escolhe outra peça. Nunca acontece quando a peça é obrigada (único lance legal ou única peça com lances). |
| **Sabedoria** | Nível 1–5 derivado do XP da peça. Define o quanto ela entende do jogo e a qualidade das dicas. |
| **XP** | Experiência acumulada pela peça entre partidas. |
| **Dica** | Sugestão de lance falada pela peça, gerada pelo motor e filtrada pela sabedoria. |
| **CPL** | *Centipawn loss*: perda, em centésimos de peão, do lance jogado em relação ao melhor lance do motor. Mede a qualidade do lance. |
| **FIDE** | Federação Internacional de Xadrez. As regras de movimento do jogo seguem as Leis do Xadrez da FIDE sem alteração. |

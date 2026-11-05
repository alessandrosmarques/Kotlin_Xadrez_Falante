# 11 — Roadmap

Os marcos estão detalhados em 60 passos no [plano da v1](14-plano-v1.md). Cada marco termina com o CI verde e uma build instalável. Estimativas em semanas para 1 dev em tempo integral (com agentes, a paralelização encurta).

| Marco | Entrega | Critério de pronto | Est. |
|---|---|---|---|
| **M0 — Fundação** | Projeto Gradle multi-módulo, *convention plugins*, Hilt, tema, navegação vazia, CI `ci.yml`, ambiente documentado (JDK 17, NDK) | `assembleDebug` e testes vazios passam no CI | 1 |
| **M1 — Regras e 2 jogadores** | `:core:regras` completo (perft), tabuleiro Compose, modo local sem personalidade, salvar/retomar, PGN | Perft passa; partida completa jogável no aparelho | 3 |
| **M2 — Motor e IA** | Build do Stockfish (3 ABIs), cliente UCI, 7 níveis, modo contra IA | IA responde dentro do RNF-04; reinício do motor testado | 2 |
| **M3 — Personalidade** | `:core:personalidade` (confiança, moral, recusa, XP, sabedoria), CPL em segundo plano, dicas por nível, resumo da partida | Testes determinísticos; recusa e obediência forçada verificadas no app | 3 |
| **M4 — Falas indexadas** | Banco de frases com id (7 sotaques), seleção, fila de prioridade, balões, reprodutor com áudio opcional por id, roteiro CSV. **Sem voz/TTS na v1** (ADR-007) | Todas as situações aparecem em balão; áudio de exemplo toca pelo id quando ligado | 1,5 |
| **M5 — Exército e skins** | Tela do exército, 2 skins, perfis, renomear, reiniciar | RF-40 a RF-45 | 2 |
| **M6 — Polimento e loja** | Animações, sons, ícone, acessibilidade básica, Macrobenchmark, política de privacidade, ficha da Play, teste fechado | Release `v1.0.0` publicada em teste fechado | 2 |

Ordem pensada para reduzir risco cedo: regras (base de tudo) → motor (maior risco técnico: NDK e execução de binário) → personalidade (maior risco de design: balanceamento).

## Depois do MVP
Vozes (áudios gravados pelo id ou TTS), exército da IA com personalidade, puzzles, en/es, tablets em paisagem, TalkBack jogável, multiplayer online.

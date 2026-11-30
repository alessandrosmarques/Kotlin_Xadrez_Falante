---
name: regras-xadrez-bruxo
description: Referência do domínio do XadrezBruxo — regras FIDE intocáveis, confiança, moral, recusa, sabedoria e XP das peças. Use antes de mexer em :core:regras, :core:personalidade, :core:motor (dicas/CPL), falas ou balanceamento, e ao revisar código dessas áreas.
---

# Domínio do XadrezBruxo

Fonte da verdade: `docs/05-modelo-personalidade.md` (números) e ADRs 003, 004 e 006. Se este resumo divergir do doc, **o doc vence** — e corrija este arquivo.

## Invariantes (nunca quebrar)
1. Lances seguem 100% a FIDE. Personalidade não cria, remove nem altera lances legais.
2. Recusa: o jogador continua na vez e escolhe outra peça. Proibida quando a peça tem o único lance legal, é a única com lances, ou só ela tira o rei do xeque. Máx. 1 recusa a cada 6 lances do jogador (passo 45).
3. Determinismo: sorteios usam `Random(semente xor hash(idPeça) xor ply)`. Mesma entrada ⇒ mesmo resultado (também em desfazer).
4. `:core:regras` e `:core:personalidade` não importam nada do Android.
5. Números de balanceamento só em `balanceamento.json`.

## Resumo do modelo
- Identidade: 16 personagens por perfil, id pela casa de origem (`cavalo-g1`). Promoção mantém identidade.
- Confiança 0–100 (início 60; regride 20% para 60 entre partidas).
- Moral = média ponderada das peças vivas (P1, C3, B3, T4, D6, R6). Confiança efetiva `ce = 0,8c + 0,2M`.
- Faixas por `ce`: ≥70 leal; 40–69 neutra; 30–39 reclama (35%) mas obedece; <30 pode recusar com `p = 0,5((30−ce)/30)² + 0,2`.
- Gatilhos: CPL do lance (+3/+1/−2/−5/−10, e −1 nas outras na capivarada), dica seguida (+4), dica ignorada e pior ≥100 cp (−6), sacrifício à toa (−6 vizinhas, −2 demais), resultado (+10/+2/−5, abandono −8).
- Sabedoria 1–5 por XP (0/100/300/700/1500): 1 só o próprio movimento → 5 explica planos. Nível define `searchmoves` e profundidade da dica.
- XP nunca cai; ser capturada dá +8.

## Ao implementar
- Escreva o teste com semente fixa antes do código.
- Cubra os casos de obediência forçada e limite de frustração.
- Toda mudança de confiança/XP sai de um registro da partida (`PersonalidadeDaPartida`), gravado com ela; o resumo e a auditoria são refeitos a partir dos registros (doc 08).

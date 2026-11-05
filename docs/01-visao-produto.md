# 01 — Visão do produto

## Resumo
**XadrezBruxo** é um jogo de xadrez para Android em que as peças são personagens vivos. As regras do tabuleiro são as oficiais da FIDE, sem nenhuma alteração; a novidade está nas peças: elas falam com o jogador, dão dicas, têm sotaques, confiam ou desconfiam de quem as comanda e ficam mais sábias a cada partida.

## Proposta de valor
- Xadrez de verdade (serve para aprender e treinar), com uma camada de personalidade que dá consequência emocional a cada lance.
- Jogar mal tem custo narrativo: peças sacrificadas à toa ficam magoadas, o exército perde a moral e algumas peças chegam a se recusar a obedecer.
- Progressão de longo prazo: o jogador forma um exército de 16 personagens que evolui com ele.

## Público
- Jogadores casuais e iniciantes que querem aprender xadrez de forma divertida (as dicas ensinam).
- Jogadores intermediários que gostam de personagens e progressão.
- Faixa etária livre (classificação indicativa a confirmar, ver [10](10-publicacao-licenca.md)).

## Pilares
1. **Xadrez íntegro** — nenhuma mecânica altera as regras FIDE. A recusa só restringe *qual peça* o jogador move, nunca a legalidade da posição.
2. **Peças com alma** — cada peça tem nome, sotaque, voz, skin, confiança e sabedoria próprias.
3. **Consequência** — confiança e sabedoria persistem entre partidas.
4. **Offline primeiro** — tudo funciona sem internet: motor, voz e falas.
5. **Aberto** — código aberto sob GPLv3 (exigência do Stockfish).

## Escopo do MVP
- Partida contra a IA (Stockfish) com níveis por ELO.
- Partida local entre 2 jogadores no mesmo aparelho.
- Personalidade completa: dicas, confiança, moral, recusa, sabedoria e XP persistentes.
- Falas em balões + voz TTS offline com sotaques.
- Skins de peças (conjunto inicial pequeno).
- Interface em pt-BR, preparada para outros idiomas (en, es depois).
- Publicação gratuita, sem anúncios, na Google Play.

## Fora do escopo do MVP
- Multiplayer online, contas, ranking.
- Puzzles, análise de partidas, tutoriais estruturados.
- Poderes que alterem regras de movimento.
- Personalidade no exército da IA (a IA usa só nível de ELO).
- Vozes gravadas por dubladores e falas geradas por LLM.
- iOS.

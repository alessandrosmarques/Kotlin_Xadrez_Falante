# 02 — Requisitos funcionais

Prioridade: **M** = obrigatório no MVP, **D** = desejável no MVP, **F** = futuro.
A coluna *Módulo* aponta para [04-arquitetura.md](04-arquitetura.md).

## Partida e regras

| ID | Requisito | Prior. | Módulo |
|---|---|---|---|
| RF-01 | Tabuleiro 8×8 com regras completas da FIDE: movimentos, captura, roque, en passant, promoção (dama, torre, bispo, cavalo), xeque, xeque-mate, afogamento. | M | `:core:regras`, `:feature:partida` |
| RF-02 | Empates: afogamento, material insuficiente, repetição tripla (reivindicada automaticamente), regra dos 50 lances, acordo entre jogadores (modo local). | M | `:core:regras` |
| RF-03 | Mover por toque (origem → destino) e por arrastar; destacar lances legais da peça selecionada e o último lance. | M | `:feature:partida` |
| RF-04 | Desfazer lance (contra a IA: desfaz o par de lances) — configurável; desfazer também reverte os efeitos de confiança/XP do lance. | D | `:feature:partida`, `:core:personalidade` |
| RF-05 | Abandonar partida e oferecer empate. | M | `:feature:partida` |
| RF-06 | Relógio opcional (sem relógio por padrão; 5, 10, 15 min, com incremento: 5+3, 10+5, 15+10 s). Decidido para a v1 (Q9). | M | `:feature:partida` |
| RF-07 | Salvar partida em andamento automaticamente e retomar ao reabrir o app. | M | `:core:dados` |
| RF-08 | Histórico de partidas com exportação PGN (compartilhar via Android Sharesheet). | D | `:core:dados`, `:core:regras` |

**Critérios de aceite (RF-01/02):** o gerador de lances passa na suíte perft de referência (posição inicial até profundidade 5 = 4.865.609 nós e as posições “Kiwipete” e demais da wiki do Chess Programming até profundidade 4).

## Modos de jogo

| ID | Requisito | Prior. | Módulo |
|---|---|---|---|
| RF-10 | Contra a IA offline, escolhendo cor (brancas, pretas, aleatória) e nível. | M | `:feature:menu`, `:core:motor` |
| RF-11 | Níveis de IA por ELO, de *Aprendiz* a *Arquimago* (ver [07](07-motor-ia.md)). | M | `:core:motor` |
| RF-12 | Local 2 jogadores no mesmo aparelho; cada jogador usa seu **perfil** e seu exército (com personalidade). Opção de girar o tabuleiro a cada vez. | M | `:feature:partida` |
| RF-13 | Até 4 perfis locais de jogador, cada um com exército próprio. | M | `:core:dados`, `:feature:exercito` |

## Personalidade (detalhes em [05](05-modelo-personalidade.md))

| ID | Requisito | Prior. | Módulo |
|---|---|---|---|
| RF-20 | Cada peça do exército do jogador é um personagem único (nome, sotaque, skin, confiança, XP), identificado pela casa de origem. | M | `:core:personalidade` |
| RF-21 | A confiança de cada peça muda conforme: qualidade do lance (CPL), seguir/ignorar conselhos, sacrifícios sem compensação, resultado da partida. | M | `:core:personalidade` |
| RF-22 | A moral do exército é calculada a partir das confianças e contagia cada peça (confiança efetiva). | M | `:core:personalidade` |
| RF-23 | Peça com confiança efetiva baixa reclama ao ser movida, mas obedece. | M | `:core:personalidade`, `:core:dialogo` |
| RF-24 | Peça com confiança efetiva muito baixa pode **recusar** o lance; o jogador continua na vez e escolhe outra peça. A recusa nunca ocorre se a peça for obrigada (único lance legal ou única peça com lances legais). | M | `:core:personalidade` |
| RF-25 | A decisão de recusa é determinística por peça e por lance. Tocar de novo a peça que recusou é insistir: ela cede depois de 1 a 3 insistências (número sorteado, também determinístico) e perde confiança se jogar (doc 05 §2.5). | M | `:core:personalidade` |
| RF-26 | Sabedoria em 5 níveis derivada do XP; o nível define o alcance da dica (só o próprio movimento → táticas do adversário e plano). | M | `:core:personalidade`, `:core:motor` |
| RF-27 | A peça ganha XP ao jogar, capturar, dar xeque, sobreviver, ter conselho seguido e também ao ser capturada. | M | `:core:personalidade` |
| RF-28 | Ao fim da partida, tela de resumo: variação de confiança, moral e XP por peça, níveis conquistados. | M | `:feature:partida` |
| RF-29 | Peão promovido mantém sua identidade (nome, XP, confiança) e passa a “conhecer” o movimento da nova peça. | M | `:core:personalidade` |

## Dicas e fala (detalhes em [06](06-dialogos-voz.md))

| ID | Requisito | Prior. | Módulo |
|---|---|---|---|
| RF-30 | Ao tocar uma peça, ela pode oferecer uma dica de lance em balão de fala; o jogador pode pedir dica explicitamente (botão). | M | `:core:dialogo`, `:feature:partida` |
| RF-31 | Peças de sabedoria alta podem alertar ameaças e sugerir lances de outras peças. | M | `:core:personalidade` |
| RF-32 | Falas exibidas em balão, que o jogador pode desligar nas configurações ("Balões de fala"; a recusa e a dica continuam na faixa sob o tabuleiro; independente do "Áudio das falas": sem balão, a peça com voz ainda fala). Cada fala tem um id com áudio opcional, que toca quando o "Áudio das falas" está ligado e o arquivo existe (ADR-007). Voz TTS só depois da v1. | M | `:core:dialogo` |
| RF-33 | Falas para as situações: dica, alerta, reclamação, recusa, captura (de/por), xeque, promoção, vitória, derrota, empate, subida de nível. | M | `:core:dialogo` |
| RF-34 | Controles: voz liga/desliga, volume, frequência de falas (pouca, normal, muita), só texto. | M | `:feature:menu` |
| RF-35 | Se a voz do idioma não estiver instalada, o app avisa uma vez e segue só com texto, oferecendo abrir as configurações de TTS do Android. (Depois da v1, junto com o TTS.) | F | `:core:dialogo` |

## Exército, skins e configurações

| ID | Requisito | Prior. | Módulo |
|---|---|---|---|
| RF-40 | Tela do exército: ver cada personagem com nome, sotaque, nível, XP, confiança e histórico resumido. | M | `:feature:exercito` |
| RF-41 | Trocar a skin de cada peça ou do exército inteiro (conjunto inicial: 2 skins). | M | `:feature:exercito` |
| RF-42 | Renomear personagens. | D | `:feature:exercito` |
| RF-43 | Temas de tabuleiro (mínimo 2). | D | `:feature:partida` |
| RF-44 | Idioma da interface (pt-BR no MVP; estrutura i18n pronta para en/es). | M | `:app` |
| RF-45 | Reiniciar exército (zera XP e confiança) com confirmação. | M | `:feature:exercito` |
| RF-46 | Créditos e licenças (Stockfish, GPLv3, link do código-fonte). | M | `:feature:menu` |

## Futuro (registrado para não perder)
- RF-F1 Multiplayer online. RF-F2 Puzzles e treino. RF-F3 Exército da IA com personalidade. RF-F4 Vozes gravadas. RF-F5 Falas por LLM opcional. RF-F6 iOS.

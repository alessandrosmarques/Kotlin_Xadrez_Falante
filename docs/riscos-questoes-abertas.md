# Riscos e questões abertas

## Riscos
| # | Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|---|
| R1 | Recusas frustram o jogador e ele abandona o app | Média | Alto | Limite de 1 recusa/6 lances (simulação do passo 45), obediência forçada, regressão da confiança entre partidas, opção “Recusas desligadas”, playtests no M3 |
| R2 | Aparelho sem voz pt-BR offline ou com voz robótica | Média | Médio | Fallback só texto, link para instalar voz, sotaque carregado no texto |
| R3 | Execução do binário Stockfish bloqueada em alguma versão/fabricante do Android | Baixa | Alto | Empacotar como `lib*.so` em `nativeLibraryDir` (padrão usado por apps de xadrez abertos); plano B: compilar como biblioteca e chamar via JNI |
| R4 | Tamanho do app por causa da NNUE | Média | Médio | AAB por ABI; avaliar rede menor ou versão do Stockfish adequada |
| R5 | CPL em segundo plano pesa em aparelhos fracos (bateria/aquecimento) | Média | Médio | Profundidade adaptativa, `Threads 1` em aparelhos com poucos núcleos, cancelar análises obsoletas |
| R6 | Falas com sotaques soarem preconceituosas/estereotipadas | Média | Alto | Tom carinhoso, revisão por pessoas da região, nada ofensivo; impacta a classificação indicativa |
| R7 | Balanceamento ruim (XP rápido/lento demais) | Alta | Médio | `balanceamento.json` + `EventoPersonagem` para análise; simulações automatizadas com o motor jogando |
| R8 | Obrigações GPL descumpridas por descuido | Baixa | Alto | Release automatizada anexa o código; tela de créditos verificada no checklist de release |

## Questões decididas
| # | Decisão | Data | Onde se aplica |
|---|---|---|---|
| Q1 | Nome e sotaque **fixos por casa de origem**; o jogador pode renomear (RF-42). Sotaque e temperamento em catálogos independentes (ADR-008). Elenco aprovado em [doc 05 §1.2](05-modelo-personalidade.md). | 04/11/2026 | `:core:personalidade`, falas |
| Q3 | Opção **"Recusas desligadas"** existe, com as recusas **ligadas por padrão**. Desligadas, as peças só reclamam. | 04/11/2026 | configurações (passo 55), doc 05 |
| Q2 | **Arte desenhada em código pelo projeto, em GPLv3** como o resto do jogo (arte de terceiros no futuro precisa ser compatível). Skins iniciais: **Clássica** (a do wireframe) e **Bruxaria**, **nas cores padrão do jogo** (peças brancas e pretas); o tabuleiro fica **só no tema padrão** (Papel), sem escolha de tema na v1. | 21/11/2026 | passo 56, doc 13, créditos |
| Q5 | **Visual e número no painel:** no tabuleiro, só o rosto e a expressão; no painel da peça e no resumo, barras com números (confiança, XP) e estrelas (sabedoria). | 04/11/2026 | passos 43, 44 e 54, doc 13 |
| Q9 | **Relógio opcional na v1:** sem relógio por padrão; 5, 10 ou 15 min, com incremento. A recusa não consome tempo além do gasto. RF-06 passa a obrigatório. | 04/11/2026 | passo 25 |
| — | *Application ID* definitivo: `br.app.asmsg.xadrez` (escolhido pelo responsável em 08/12/2026, Q6; antes, o provisório `io.github.alessandrosmarques.xadrezbruxo`). Os pacotes do código (`namespace`) não mudaram. | 04/11/2026 | passo 4 |
| — | Repositório público `github.com/alessandrosmarques/Kotlin_Xadrez_Falante` desde 23/12/2026 (GPLv3/ADR-002); o antigo, `Kotlin_Xadrez`, ficou privado, com os PRs #1–#75. Commits com o e-mail noreply do GitHub. `agentes-xadrez/` fora do versionamento. | 04/11/2026 | passo 3, passo 60 |
| — | Fontes: Kalam (títulos e falas) + Shantell Sans (interface), ambas SIL OFL 1.1, embutidas no app. | 05/11/2026 | passo 5, créditos (passo 55) |

## Questões abertas (decidir antes do marco indicado)
| # | Questão | Até |
|---|---|---|
====

| Q4 | Confiança e XP devem poder ser reiniciados por peça ou só o exército inteiro? | M5 |
| Q6 | Domínio/identificador para o *application ID* (decidido em 08/12/2026: `br.app.asmsg.xadrez`) e conta da Play | M6 |
| Q7 | Nome final do app e verificação de marca | M6 |
| Q8 | Público-alvo inclui menores de 13 anos (programa Families)? | M6 |

# 05 — Modelo de personalidade

Especificação de referência do `:core:personalidade`. Todos os números são **valores iniciais de balanceamento**: ficam num arquivo de configuração (`balanceamento.json`) e podem ser ajustados sem mudar código.

**No arquivo (passo 36):** seção `personalidade` de `core/dominio/src/main/resources/balanceamento.json`, com três partes:
- `confianca`: §2, incluindo `por_cpl`, `dica`, `sacrificio_a_toa` e `fim_da_partida`;
- `sabedoria`: §3.1 e §3.2, com `dica_escopo`, `dica_profundidade` e `dica_multipv` por nível;
- `xp`: §3.3.

Os tipos ficam em `:core:personalidade` (`BalanceamentoDaPersonalidade` e o pacote `personalidade.balanceamento`). Cada um valida as próprias faixas ao ser criado, e um valor fora da faixa vira erro com o caminho do campo (por exemplo, `personalidade, confianca.recusa.base: fora de 0..1`). Se um número mudar aqui, mude junto o arquivo e, se for o caso, o `assets/balanceamento.json` da habilidade do Copilot Studio.

Regra inviolável: **nada aqui altera a legalidade dos lances**. O modelo só decide falas, dicas e se uma peça aceita ser movida.

## 1. Identidade
- Cada perfil tem um exército de 16 personagens, identificados pela casa de origem: `rei-e1`, `dama-d1`, `torre-a1`, `torre-h1`, `bispo-c1`, `bispo-f1`, `cavalo-b1`, `cavalo-g1`, `peao-a2` … `peao-h2`. Ao jogar de pretas, o mesmo exército ocupa as casas espelhadas.
- Atributos persistentes: `nome`, `sotaque`, `skin`, `confianca` (0–100), `xp`.
- Peão promovido mantém identidade, confiança e XP; passa a se mover (e a “conhecer”) como a nova peça até o fim da partida.
- **Nome, sotaque e temperamento são fixos por casa de origem** (Q1, decidido em 04/11/2026). Todo exército novo começa com o mesmo elenco abaixo, e o jogador pode renomear depois (RF-42). Sotaque e temperamento não mudam.
- Atributo extra: `temperamento` (id do catálogo).
- O exército da IA mostra rostos e expressões, mas não tem personalidade persistente na v1 (RF-F3 fica para depois).

### 1.1 Catálogos de sotaque e temperamento
Sotaque e temperamento são **bases independentes** ([ADR-008](adr/ADR-008-catalogos-sotaque-temperamento.md)), em `core/personalidade/src/main/resources/catalogo/`. O personagem só referencia um id de cada. Para incluir um item novo, basta uma entrada no catálogo, sem mudar o código. O temperamento orienta as falas e a expressão base do rosto, mas **não altera números**: todo personagem segue o mesmo modelo de confiança.

**Sotaques (`sotaques.json`)**
| Id | Nome | Marca na fala |
|---|---|---|
| `carioca` | Carioca | gírias do Rio ("caraca", "mermão") |
| `nordestino` | Nordestino | "oxente", "arretado", "visse" |
| `gaucho` | Gaúcho | "bah", "tchê", "tri" |
| `mineiro` | Mineiro | "uai", "sô", "trem" |
| `caipira` | Caipira | interior paulista, "r" puxado na grafia |
| `italiano` | Italiano | estrangeiro falando português ("mamma mia") |
| `ingles` | Inglês | estrangeiro formal ("my dear", "indeed") |
| `arcaico` | Arcaico | português culto e arcaico da corte, sem gírias ("Vossa Mercê", "rogo", "atentai"); desde 06/12/2026, de todas as peças que não são peões |

**Temperamentos (`temperamentos.json`)**
| Id | Nome | Comportamento na fala | Expressão base |
|---|---|---|---|
| `nervoso-cauteloso` | Nervoso e cauteloso | se preocupa com tudo e evita riscos | sobrancelha preocupada, sorriso de dentes |
| `confiante-mandao` | Confiante e mandão | dá ordens e se exibe | sorriso, cílios, mãos na cintura |
| `tranquilo-leal` | Tranquilo e leal | fala pouco, apoia o jogador | sobrancelha neutra, sorriso leve |
| `protetor-brincalhao` | Protetor e brincalhão | defende os colegas, faz piada | sorriso largo |
| `sabio-sonolento` | Sábio e sonolento | fala devagar e vê longe | pálpebras caídas |
| `educado-ironico` | Educado e irônico | gentil com uma ponta de deboche | sorriso torto |
| `aventureiro` | Aventureiro | quer atacar e pular para a frente | olhar para a frente, sorriso |
| `orgulhoso-desconfiado` | Orgulhoso e desconfiado | recusa lances "bobos" com desdém | sobrancelha brava, pálpebra |
| `otimista` | Otimista | vê o lado bom de tudo | sorriso |
| `agitado` | Agitado | fala sem parar | boca aberta, olhar inquieto |
| `dramatico` | Dramático | tudo é uma tragédia ou uma glória | sobrancelha preocupada, boca em "o" |
| `valente` | Valente | quer ir para o centro e lutar | sobrancelha neutra, boca reta |
| `medroso` | Medroso | reclama de ir na frente e sua frio | sobrancelha preocupada, suor |
| `esperto-piadista` | Esperto e piadista | piadas rápidas | sorriso torto |
| `formal` | Formal | pede licença até para capturar | sobrancelha neutra, boca reta |
| `preguicoso` | Preguiçoso | prefere ficar quieto no canto | pálpebras caídas, boca reta |

A expressão do rosto em jogo é a expressão base do temperamento, modulada pelo humor (confiança efetiva).

**Implementado (passo 43).** `Humor` (`personalidade.humor`) sai da faixa da confiança efetiva: leal é confiante, neutra é neutro, desconfiada é desconfiado e rebelde é bravo. A peça atacada e sem defesa fica **com medo**, na frente de qualquer faixa. `Humor.modular` muda só o que o humor mostra e mantém o resto do temperamento, para cada personagem seguir reconhecível:
- **neutro:** a própria base;
- **confiante:** sorri (o sorriso torto do irônico fica torto) e não sua;
- **desconfiado:** sobrancelha preocupada e boca reta;
- **bravo:** sobrancelha brava, careta, mãos na cintura e olhos abertos;
- **com medo:** sobrancelha preocupada, boca em "o", braços para cima e suor.

As peças sem personalidade (as do computador) ficam com o rosto do wireframe.

### 1.2 Elenco (`elenco.json`)
Aprovado pelo responsável em 04/11/2026. **Desde o playtest (passo 57, 01/12/2026), cada peça se chama pelo próprio tipo** (Rei, Dama, Torre, Bispo, Cavalo, Peão); os nomes próprios do elenco inicial ("Dom Tibúrcio", "Galopante"...) saíram, decisão do responsável. Sotaque e temperamento continuam por casa de origem, e o jogador pode dar um apelido na tela do exército (passo 54). O nome pode repetir: o carregador só exige que não seja vazio.

| Id | Nome | `sotaqueId` | `temperamentoId` |
|---|---|---|---|
| `rei-e1` | Rei | `arcaico` | `nervoso-cauteloso` |
| `dama-d1` | Dama | `arcaico` | `confiante-mandao` |
| `torre-a1` | Torre | `arcaico` | `tranquilo-leal` |
| `torre-h1` | Torre | `arcaico` | `protetor-brincalhao` |
| `bispo-c1` | Bispo | `arcaico` | `sabio-sonolento` |
| `bispo-f1` | Bispo | `arcaico` | `educado-ironico` |
| `cavalo-b1` | Cavalo | `arcaico` | `aventureiro` |
| `cavalo-g1` | Cavalo | `arcaico` | `orgulhoso-desconfiado` |
| `peao-a2` | Peão | `caipira` | `otimista` |
| `peao-b2` | Peão | `carioca` | `agitado` |
| `peao-c2` | Peão | `italiano` | `dramatico` |
| `peao-d2` | Peão | `gaucho` | `valente` |
| `peao-e2` | Peão | `mineiro` | `medroso` |
| `peao-f2` | Peão | `nordestino` | `esperto-piadista` |
| `peao-g2` | Peão | `ingles` | `formal` |
| `peao-h2` | Peão | `caipira` | `preguicoso` |

Distribuição: arcaico 8 (Rei, Dama, Torres, Bispos e Cavalos), caipira 2 e um peão de cada outro sotaque. **Desde 06/12/2026 (pedido do responsável), as peças que não são peões falam o português culto e arcaico, sem gírias** (`arcaico.json`); os sotaques regionais e estrangeiros ficaram com os peões. Antes, o Rei era mineiro, a Dama carioca, as Torres caipira e nordestina, os Bispos italiano e inglês e os Cavalos nordestino e gaúcho. O temperamento de cada nobre continua, nas falas marcadas com ele.

### 1.3 Implementado (passo 37)
- **Arquivos.** `core/personalidade/src/main/resources/catalogo/` guarda `sotaques.json`, `temperamentos.json` e `elenco.json`, com o conteúdo das tabelas acima.
  - O sotaque tem também a voz do doc 06 §2: tom e velocidade (`menor`, `padrao`, `maior`) e o locale opcional dos estrangeiros.
  - O temperamento tem `estilo_de_fala`, as tags que as falas podem usar, e `expressao_base`, com os códigos do desenho do `:core:ui`: sobrancelha, boca, pose, pálpebra e suor, mais a intenção do olhar (`centro`, `frente`, `inquieto`), que o passo 43 transforma em direção.
- **Carregador.** O `CarregadorDeCatalogos` (`personalidade.catalogo`) aceita só ids em kebab-case sem repetir, códigos conhecidos e os 16 personagens exatos, com nomes que não se repetem. No fim, confere que todo `sotaque_id` e `temperamento_id` existe e está ativo; se não, devolve `ErroCatalogo.ReferenciaInexistente` com o personagem. Campo desconhecido é erro.
- **Identidade.** O personagem se identifica por `IdPersonagem` (tipo + casa de origem das brancas; de pretas, a casa espelhada). `Identidades.aposLances(inicial, lances)` diz quem está em cada casa, refeito do histórico como a posição:
  - a identidade anda com a peça;
  - sai na captura, inclusive en passant;
  - a torre a leva no roque;
  - o peão promovido continua o mesmo personagem (RF-29).

  Numa posição montada, só as peças na casa de origem ganham identidade.

## 2. Confiança

### 2.1 Valores
- Personagem novo: **60**. Limites: 0–100.
- Entre partidas, a confiança regride 20% em direção a 60 (`c = c + 0,2 × (60 − c)`), para que o jogador sempre possa se recuperar.

### 2.2 Moral e contágio
- **Moral** `M` = média das confianças das peças **vivas**, ponderada por peso de liderança: peão 1, cavalo 3, bispo 3, torre 4, dama 6, rei 6.
- **Confiança efetiva** de cada peça: `ce = 0,8 × c + 0,2 × M` (era 0,7/0,3 até o passo 45). É o valor usado em reclamação e recusa.
- Assim, um exército desconfiado arrasta até as peças leais (afeta outras peças), e uma peça magoada se recupera num exército confiante.

### 2.3 Gatilhos
A qualidade do lance usa o **CPL** (perda em centipeões em relação ao melhor lance do motor, com análise do lance jogado).

| Evento | Quem é afetado | Δ confiança |
|---|---|---|
| Lance excelente (CPL ≤ 10) | peça movida | +3 |
| Lance bom (CPL ≤ 50) | peça movida | +1 |
| Imprecisão (CPL ≤ 100) | peça movida | −2 |
| Erro (CPL ≤ 300) | peça movida | −5 |
| Capivarada (CPL > 300) | peça movida −10; todas as outras −1 (era −2 até o passo 45) | |
| Seguiu a dica da peça | peça que deu a dica | +4 |
| Ignorou a dica e o lance jogado foi ≥ 100 cp pior que a dica | peça que deu a dica | −6 |
| Ignorou a dica, mas jogou tão bem quanto (diferença < 30 cp) | peça que deu a dica | +1 (respeito) |
| Sacrifício à toa: peça capturada e, 2 lances depois, a avaliação caiu ≥ 150 cp sem recuperar material | peças a até 2 casas da capturada −6; demais −2 | |
| Sacrifício com propósito: peça capturada sem queda de avaliação (ou com melhora) | todas | +1 |
| Vitória | todas | +10 |
| Empate | todas | +2 |
| Derrota | todas | −5 |
| Abandono | todas | −8 |

### 2.4 Faixas de comportamento (pela confiança efetiva)
| Faixa | Nome | Comportamento |
|---|---|---|
| ≥ 70 | Leal | Fala com entusiasmo; dicas espontâneas mais frequentes. |
| 40–69 | Neutra | Comportamento padrão. |
| 30–39 | Desconfiada | Ao ser movida, **reclama mas obedece** (chance de reclamar 35%). |
| < 30 | Rebelde | Pode **recusar**. Quando obedece, sempre reclama. |

### 2.5 Recusa
- Só para `ce < 30`. Probabilidade: `p = 0,5 × ((30 − ce) / 30)^2 + 0,2` (ce 29 → ~20%; ce 0 → 70%).
- **Obediência forçada** (nunca recusa): a peça tem o único lance legal da posição; ou é a única peça com lances legais; ou o jogador está em xeque e todos os lances que saem do xeque são dessa peça.
- **Limite de frustração**: no máximo 1 recusa a cada 6 lances do jogador; nunca 2 recusas no mesmo lance.
- **Determinismo**: o sorteio usa `Random(semente_partida xor hash(idPeça) xor ply)`. Tocar de novo a mesma peça no mesmo lance dá o mesmo resultado; desfazer e refazer também.
- Efeito: o jogador continua na vez e escolhe outra peça **ou insiste**. A recusa não é um lance e não conta para relógio além do tempo gasto.
- **Insistência** (24/11/2026, depois do teste do passo 43: a recusa sem saída desanimou o jogador): tocar de novo a peça que recusou é insistir. Ela cede depois de um número sorteado de insistências, de `insistencias.minima` a `insistencias.maxima` (1 a 3), o mesmo para a peça no lance (`Random(semente xor hash(id) xor ply)`, o número seguinte ao da recusa). Cedida, vai reclamando e, se jogar o lance, perde `ao_ceder` (−5) de confiança. Assim a recusa nunca impede a jogada que o jogador quer, mas tem custo.
- Configuração de acessibilidade: “Recusas desligadas” (as peças só reclamam). Ver [riscos](riscos-questoes-abertas.md).

### 2.6 Simulação de balanceamento (passo 45)
**Como roda.** `.\gradlew.bat :core:dominio:simularBalanceamento` (fora do `test`; cerca de 2 min). Opcional: `-PsimulacaoCarreiras=4 -PsimulacaoPartidas=100`. O relatório sai em `core/dominio/build/simulacao/relatorio-balanceamento.md`.

**O que simula.** A `Simulacao` (testes do `:core:dominio`, pacote `simulacao`) joga carreiras de partidas seguidas com o mesmo exército guardado, pelo mesmo caminho do app:
- o toque na peça, que obedece, reclama ou recusa (se recusa, o jogador escolhe outra);
- a análise de cada lance do jogador;
- o fim da partida;
- a regressão da confiança entre partidas.

Os jogadores são o `JogadorSimulado`, uma busca de 2 meios-lances por material, sem motor. Ele sorteia o lance pela diferença para o melhor, com uma temperatura em centipeões:
- **fraco:** 200;
- **médio:** 100;
- **forte:** 40.

O adversário não tem personalidade e joga como o médio, porque o jogador escolhe um nível da IA parecido com o dele. A simulação não pede dicas. Como a dica seguida dá confiança, ela é pessimista para quem pede dicas.

**Faixa acordada.** O jogador médio deve ter de 1 a 3 recusas por partida. Num exército bem tratado, nenhuma. O fraco fica limitado pelo intervalo entre recusas.

**Resultado** (20/11/2026, 4 carreiras × 100 partidas por perfil, cerca de 45 lances do jogador por partida):

| Perfil | CPL médio | V/E/D % | Recusas/partida | Partidas sem recusa | Reclamações/40 lances | Moral no início |
|---|---|---|---|---|---|---|
| Fraco | 104 | 16/3/82 | 5,3 | 3% | 35 | 21 |
| Médio | 62 | 43/4/53 | **1,7** | 49% | 12 | 46 |
| Forte | 21 | 74/3/24 | 0,0 | 100% | 0 | 86 |

Com os números de antes (rebelde < 20, `ce = 0,7c + 0,3M`, recusa base 0,1, 1 a cada 3 lances, reclamar 60%, capivarada −2 nas outras), contra um adversário um pouco mais forte, o médio tinha 0,8 recusa e 14,5 reclamações por partida, abaixo da faixa e com balões demais. O fraco tinha 5 recusas.

**Mudanças do passo 45:**
- faixa rebelde abaixo de 30;
- peso da moral 0,2;
- base da recusa 0,2;
- no máximo 1 recusa a cada 6 lances;
- chance de reclamar 35%;
- capivarada tira 1 das outras peças.

**Progressão (médio).** Partida em que a mediana dos personagens chega a cada nível:

| Tipo | Nível 2 | Nível 3 | Nível 4 | Nível 5 |
|---|---|---|---|---|
| Peão | 5 | 13 | 29 | 57 |
| Cavalo/bispo | 5 | 12–13 | 26 | 52–53 |
| Torre | 4 | 10 | 23 | 45 |
| Dama | 3 | 7 | 13 | 22 |
| Rei | 2 | 7 | 16 | 35 |

A progressão de XP não mudou: os números de XP e a escada ficaram como estavam.

### 2.6 Implementado (passo 38)
- **Onde fica.** `ModeloDeConfianca` (`personalidade.confianca`) aplica os números das `RegrasDeConfianca` (`balanceamento.json`).
- **Sem estado próprio e sem sorteio.** `ConfiancaDoExercito` guarda a confiança dos 16 personagens de um exército. Cada `EventoDeConfianca` devolve um exército novo, com os valores presos a 0–100.
  - Os eventos são: `LanceAvaliado` (CPL), `DicaSeguida`, `DicaIgnorada` (diferença para a dica), `SacrificioAToa` (casa da captura), `SacrificioComProposito` e `FimDaPartida` (`Desfecho`).
  - Desfazer é refazer pelo histórico (passo 42).
- **Quem conta como "todas".** Nos eventos da partida, são as peças vivas do exército (`PecaEmJogo`: tipo atual e casa). No fim da partida, são os 16, porque todos jogaram.
- **Vizinhas no sacrifício à toa.** São as peças a até `raio_casas` da casa da captura, medindo como o rei anda.
- **Moral e confiança efetiva.** A moral usa o tipo atual da peça, então o peão promovido a dama pesa 6. `efetiva` aplica `ce = 0,8 × c + 0,2 × M`, e `faixa` dá a faixa do §2.4.
- **Entre partidas.** `entrePartidas` faz a regressão de 20% em direção a 60, arredondando.
- **Classificar o sacrifício.** `classificarSacrificio(queda, recuperouMaterial)` diz se a captura foi à toa, com propósito ou nenhum dos dois. Medir a queda com o motor fica para a integração no fluxo do lance (passo 42).

### 2.7 Implementado (passo 39)
- **Quem decide.** O `DecisorDeObediencia` (`personalidade.obediencia`) decide, pela confiança efetiva, se a peça tocada obedece, reclama ou recusa (`Obediencia`):
  - leal e neutra obedecem;
  - a desconfiada reclama com a chance `chance_de_reclamar_desconfiada`;
  - a rebelde recusa com a chance do §2.5 (`chanceDeRecusa`) e, quando não recusa, sempre reclama.
- **Sorteio.** É `Random(semente xor codigo.hashCode() xor ply)`, com o código estável do personagem (`rei-e1`). Por isso a decisão é a mesma ao tocar de novo e ao desfazer e refazer (RF-25).
- **Obediência forçada.** `obrigacao(posicao, origem)` diz o motivo: `UNICO_LANCE`, `UNICA_SAIDA_DO_XEQUE` ou `UNICA_PECA`. A peça obrigada nunca recusa.
- **Limite de frustração.** O `ContextoDoToque` traz os lances do jogador desde a última recusa: `0` quando ela foi neste lance, `null` quando ainda não houve. Só há recusa a partir de `lances_entre_recusas`, ou seja, nunca duas no mesmo lance.
- **Recusas desligadas.** Com `recusasLigadas = false` (opção de Q3, configurável no passo 55), a peça só reclama.
- **Fora do escopo do decisor.** Ligar a decisão ao toque na tela e ao `JogarLance` fica para o passo 42.

### 2.8 Na partida (passo 42)
- **Registros.** O estado de cada exército é refeito do começo da partida, como a posição (RNF-12). Entram o exército do começo, os lances e os `Registro`, os fatos que não saem só dos lances:
  - `LanceAnalisado`: a análise do lance, com a melhor avaliação e a do lance jogado;
  - `DicaMostrada`: quem sugeriu e qual lance;
  - `DicaAvaliada`: o CPL do lance da dica, quando o jogador jogou outro;
  - `Recusa`.
- **Ordem dos eventos.** O `ModeloDaPartida` aplica, a cada lance do exército, a dica seguida ou ignorada e depois a qualidade do lance (CPL). Nos lances do adversário vem o sacrifício resolvido `lances_depois` lances depois da captura; no fim, o resultado. O XP vem do `ModeloDeXp`.
- **Sacrifício.** Compara a melhor avaliação de antes do lance que deixou a peça ser capturada com a avaliação de `lances_depois` lances depois da captura, as duas do ponto de vista do exército. A avaliação logo depois daquele lance não serve, porque o motor já conta a peça perdida. Também confere se o material voltou.
- **Quem tem personalidade.** Contra a IA, só o exército do jogador, a partir do exército guardado. No modo local, os dois lados começam do zero e nada é guardado até os perfis (passo 53), por decisão do responsável de 19/11/2026.
- **Exército guardado.** É gravado na mesma transação de cada lance (RNF-10). Com a partida encerrada, vai já com a regressão entre partidas; desfazer o fim recalcula sem ela. O nível da dica é o do começo da partida.
- **Desfazer e refazer.** Desfazer tira os registros dos lances desfeitos e os guarda. Refazer **o mesmo lance** no mesmo ponto devolve a análise, a dica e a recusa dele, e o estado volta a ser exatamente o de antes, sem analisar de novo. Outro lance esquece o que foi desfeito.
- **Toque na peça.** O `PersonalidadeEmJogo.tocar` decide se a peça obedece, reclama ou recusa:
  - tocar de novo a peça que já recusou neste lance é insistir (`Registro.Insistencia`): ela recusa até o número sorteado (`DecisorDeObediencia.insistenciasParaCeder`) e então cede (`ReacaoAoToque.cedeu`), e a faixa avisa "Galopante cedeu, mas perde confiança se for."; o lance jogado por ela gera `EventoDeConfianca.CedeuAInsistencia`;
  - na recusa, o tabuleiro solta a peça e a faixa avisa só "Cavalo recusou.": que dá para insistir o jogador descobre sozinho (decisão do responsável depois do teste no celular, 28/11/2026);
  - a reclamação aparece como "Cavalo resmunga, mas vai.".

  O balão, o painel e a moral na tela são do passo 43.

## 3. Sabedoria

### 3.1 Níveis
| Nível | Nome | XP mínimo | O que a peça entende |
|---|---|---|---|
| 1 | Aprendiz | 0 | Só o próprio movimento. Sugere entre os próprios lances com análise rasa (pode errar). |
| 2 | Iniciado | 100 | Percebe ameaças **a si mesma** (está atacada, está indefesa). |
| 3 | Adepto | 300 | Entende os movimentos das outras peças: alerta ameaças a qualquer peça e pode sugerir lance de outra peça (“acho que o Bispo devia ir a c4”). |
| 4 | Mago | 700 | Entende técnicas do adversário: nomeia táticas (garfo, cravada, espeto, ataque descoberto, mate em 1–2) contra nós e a favor. |
| 5 | Arquimago | 1500 | Explica planos (abrir coluna, atacar o roque, trocar para final ganho) e enxerga a melhor continuação. |

### 3.2 Como a sabedoria filtra a dica
A dica sempre vem do Stockfish (doc [07](07-motor-ia.md)), restrita e limitada pelo nível:

| Nível | Lances considerados (`searchmoves`) | Profundidade | Extras |
|---|---|---|---|
| 1 | só os da própria peça | 1 | — |
| 2 | só os da própria peça | 4 | alerta se a peça está atacada e indefesa |
| 3 | todos os lances do jogador | 8 | alertas para qualquer peça |
| 4 | todos | 12 | nomeia táticas pelo detector do `:core:regras` |
| 5 | todos, `MultiPV 3` | 16 | explica o plano com base na linha principal |

Consequência desejada: peças pouco sábias às vezes dão dicas ruins — é o comportamento “só conheço meu movimento”. O jogador aprende em quem confiar.

**Implementado (passo 41).**
- **Alcance no balanceamento.** Cada nível do `balanceamento.json` tem `dica_alcance`: `proprio_lance`, `ameacas_a_si`, `ameacas_a_todas`, `taticas` ou `plano`. Cada um inclui os anteriores e nunca diminui de um nível para o seguinte.
- **Montagem da dica.** O `Conselheiro` (`personalidade.dica`) monta o pedido ao motor: nos níveis 1 e 2, `searchmoves` com os lances da própria peça; se ela não tem lance, o motor nem é consultado. Com as linhas do motor e o detector de táticas do `:core:regras`, ele monta a `Dica`:
  - o lance sugerido;
  - os `Alerta` (peça atacada e sem defesa, tática contra, tática a favor);
  - no arquimago, o plano (até 4 lances da linha principal) e as alternativas do `MultiPV`.
- **Caso de uso.** O `PedirDica` (`dominio.dica`) escolhe quem aconselha: a peça tocada ou, sem seleção, a viva mais sábia; no empate, a mais confiante e depois a ordem do elenco (decidido em 19/11/2026). Se o motor falha, a dica sai só com os alertas.
- **Dica espontânea (RF-30).** Ao tocar numa peça, ela pode oferecer uma dica sozinha: 30% se leal, 10% se neutra, nunca se desconfiada ou rebelde (`confianca.dica_espontanea`, decidido em 19/11/2026). O sorteio usa a semente da partida, a peça, o lance e um sal próprio, então tocar de novo dá o mesmo resultado.
- **Na tela.** O botão "Dica" vem destacado, primeiro na fileira de ações. O texto aparece na faixa sob o tabuleiro, com frases do `strings.xml`; o balão e as falas com sotaque chegam nos passos 43 e 46.
- **Pendente do passo 42.** Até lá o XP e a confiança não são salvos: na partida, todas as peças estão no nível 1 e com confiança 60.

### 3.3 XP
| Evento | XP |
|---|---|
| Participar da partida (começou no tabuleiro) | +5 |
| Cada lance feito pela peça | +2 |
| Capturar | +3 × valor da peça capturada (P1, C/B3, T5, D9) |
| Dar xeque | +5 |
| Dar xeque-mate | +30 |
| Ter a dica seguida | +6 |
| **Ser capturada** (aprende com o erro) | +8 |
| Sobreviver até o fim | +15 |
| Bônus de vitória / empate | +20 / +8 |
| Ser promovido | +25 |

XP nunca diminui. Subida de nível gera fala própria e aparece no resumo da partida.

### 3.4 Implementado (passo 40)
- **Onde fica.** O `ModeloDeXp` (`personalidade.sabedoria`) usa a `TabelaDeXp` e a `EscadaDeSabedoria` do `balanceamento.json`.
- **Eventos da partida.** `eventosDaPartida(inicial, lances, cor, dicasSeguidas, desfecho)` lê do histórico os `EventoDeXp` do exército, com a identidade de cada peça (passo 37):
  - quem começou no tabuleiro;
  - cada lance, e no roque só o do rei;
  - capturas, inclusive en passant, xeque, xeque-mate e promoção (o peão promovido segue o mesmo personagem);
  - quem foi capturado;
  - as dicas seguidas;
  - se a partida acabou, quem sobreviveu e o bônus de vitória ou empate para quem participou.
- **Subida de nível.** O nível muda só **entre partidas**: durante o jogo vale o nível do começo, para a dica não mudar de alcance no meio. `encerrar(antes, eventos)` soma o XP, que nunca diminui, e devolve quem subiu (`SubidaDeNivel`), inclusive pulando níveis.
- **Ritmo de progressão.** O teste das curvas de XP (`ModeloDeXpTest`) fixa quantas partidas cada perfil leva até cada nível:

  | Perfil (XP por partida) | Nível 2 | Nível 3 | Nível 4 | Nível 5 |
  |---|---|---|---|---|
  | Peça ativa vencendo (69) | 2 | 5 | 11 | 22 |
  | Peça ativa empatando (44) | 3 | 7 | 16 | 35 |
  | Peão parado perdendo (20) | 5 | 15 | 35 | 75 |
  | Peão que avança e cai (19) | 6 | 16 | 37 | 79 |

  Mudar a tabela ou a escada muda essa tabela, e a mudança precisa ser consciente.

### 3.5 Resumo da partida (passo 44, RF-28)
- **De onde sai.** `ModeloDaPartida.resumo` (`personalidade.partida`) refaz o exército do começo e do fim da partida com os mesmos lances e registros do estado que é gravado. Por isso o resumo bate com os eventos. `PersonalidadeEmJogo.resumo` devolve um `ResumoDoExercito` por lado com personalidade (contra a IA, só o do jogador; no modo local, os dois), e só com a partida encerrada.
- **O que traz.**
  - Para cada um dos 16 personagens: a confiança no começo e no fim, o XP ganho, o nível antes e depois e se sobreviveu.
  - A moral antes e depois.
- **Valores do fim.** Confiança e moral são as do fim da partida, **antes** da regressão entre partidas (§2.1): o resumo mostra o efeito da partida. A regressão só aparece na próxima partida.
- **Ordem.** Primeiro quem subiu de nível, depois quem ganhou mais XP. No empate vale a ordem do §1.
- **Fala de encerramento.** Quem abre o resumo fala. Se subiu de nível, a situação é `subiu_nivel`; senão, é o resultado (`vitoria`, `derrota` ou `empate`; o abandono conta como derrota). Até o banco de falas (passos 46–48), o texto vem de quatro frases provisórias no `strings.xml`.

## 4. Modo local (2 jogadores)
Cada lado usa o exército do seu perfil; o modelo é aplicado aos dois lados de forma independente. Contra a IA, só o exército do jogador tem personalidade (MVP).

## 5. Interface do módulo (rascunho)
```kotlin
interface Personalidade {
    fun decidirObediencia(peca: IdPeca, ctx: ContextoLance): Obediencia // Obedece | Reclama | Recusa
    fun parametrosDica(peca: IdPeca): ParametrosDica                    // searchmoves, profundidade, extras
    fun aplicar(eventos: List<EventoPartida>): EstadoExercito          // puro, sem efeitos colaterais
    fun encerrar(resultado: Resultado): ResumoPartida
}
```

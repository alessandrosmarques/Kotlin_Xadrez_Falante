# 13 — Identidade visual e wireframe

Versão 0.2 — 04/11/2026. O estilo foi aprovado pelo responsável pelo produto em 02/11/2026. Em 04/11/2026 a vista do tabuleiro passou de perspectiva para **vista de cima, neutra**.

![Wireframe do tabuleiro](visual/wireframe-tabuleiro.jpg)

A imagem [`visual/wireframe-tabuleiro.jpg`](visual/wireframe-tabuleiro.jpg) é a **referência oficial** do visual do jogo: estilo, paleta, enquadramento e tom das peças. Telas, assets e skins devem ser conferidos contra ela.

## Arquivos em `docs/visual/`

| Arquivo | O que é |
|---|---|
| `wireframe-tabuleiro.jpg` | Wireframe aprovado (1080×1350, retrato). |
| `wireframe-tabuleiro.html` | Fonte vetorial (SVG gerado por JS) do wireframe. Tem a vista do tabuleiro, as expressões e os balões. |
| `pecas.js` | Desenho das peças (formas, rostos, braços), gradientes e filtros, compartilhado pelos wireframes. |
| `wireframe-partida.html` / `.jpg` | Wireframe da **tela de partida** (celular 1080×2400). Ver seção abaixo. |
| `wireframe-exercito.html` / `.jpg` | Wireframe da **tela do exército com carrossel** (celular 1080×2400), aprovado em 01/12/2026. Ver "Tela do exército". |
| `renderizar.ps1` | Gera o JPG a partir do HTML com o Chrome headless e `System.Drawing` (sem dependências). Aceita `-Html`, `-Jpg`, `-Largura` e `-Altura`. |
| `comparacao-fontes.jpg` | Comparação das fontes candidatas (Patrick Hand, Kalam, Shantell Sans, Caveat). |
| `icone/` | Ícone do app (tabuleiro com o peão, aprovado em 05/12/2026; antes, o peão bruxo): `gerar_icone.py` gera os VectorDrawables do ícone adaptável e o `icone-play.svg` da ficha da Play. Ver "Ícone do app". |
| `capturas/` | Capturas do app no emulador, usadas como evidência dos passos (ex.: `passo05-menu.png`). |
| `rascunho-v1-glifos.jpg` | Primeiro rascunho (glifos Unicode, visual genérico). Rejeitado; mantido só como histórico. |
| `rascunho-v2-retangular.jpg` | Segunda versão: mesmo estilo, mas com o tabuleiro alongado (parecia retangular). Substituída em 02/11/2026; mantida como histórico. |
| `rascunho-v3-perspectiva.jpg`, `rascunho-partida-v1-perspectiva.jpg` | Versões com perspectiva suave (câmera atrás das brancas). Substituídas em 04/11/2026: a vista favorecia um jogador e ainda parecia retangular. |

Regerar os JPGs (PowerShell, na raiz do projeto):
```powershell
.\docs\visual\renderizar.ps1
.\docs\visual\renderizar.ps1 -Html docs\visual\wireframe-partida.html -Jpg docs\visual\wireframe-partida.jpg -Largura 1080 -Altura 2400
```

## Tela de partida (wireframe)

![Wireframe da tela de partida](visual/wireframe-partida.jpg)

Versão 0.1, 03/11/2026, aguardando aprovação. Mostra a Italiana após 1.e4 e5 2.Cf3 Cc6 3.Bc4 Bc5, com as brancas na vez e um momento de recusa.

| Bloco (de cima para baixo) | Conteúdo | Requisitos |
|---|---|---|
| Barra do adversário | menu, avatar (rosto da peça), nome do nível de IA, cor e ELO, relógio | RF-06, RF-10, RF-11 |
| Histórico | lances em notação portuguesa (R, D, T, B, C); o último lance fica destacado em azul | RF-08 |
| Tabuleiro | tabuleiro quadrado do wireframe aprovado. Último lance em azul translúcido, peça selecionada em amarelo, lances legais como bolinhas no centro da casa, captura como contorno vermelho tracejado da casa | RF-01, RF-03 |
| Balão | fala da peça (aqui, a recusa do cavalo-g1) | RF-23, RF-24, RF-32 |
| Aviso | faixa escura curta: "O cavalo recusou." (sem dizer que dá para insistir: o jogador descobre) | RF-24 |
| Barra do jogador | nome, cor, de quem é a vez, barra de moral do exército, relógio | RF-22 |
| Painel da peça | retrato, nome do personagem, identidade (casa de origem), sotaque, confiança (barra vermelha quando baixa e rótulo de humor), sabedoria em 5 estrelas, XP do nível | RF-20, RF-21, RF-26, RF-27, RF-40 |
| Ações | Dica (destacada), Desfazer, Empate, Desistir, Voz (a Dica entrou no passo 41; no botão compacto o texto encolhe para caber, sem cortar) | RF-04, RF-05, RF-30, RF-34 |

**Implementado (passo 43).**
- **Barra do adversário:** com o avatar do computador, o rei dele num círculo.
- **Barra do jogador:** com a moral do exército em azul caneta e a porcentagem.
- **Painel da peça** (`PainelDaPecaTela`), da última peça tocada, inclusive a que recusou:
  - retrato com o rosto do humor;
  - nome, identidade e sotaque;
  - confiança efetiva em barra, vermelha na desconfiada e na rebelde, azul na neutra e verde na leal, com o rótulo do humor;
  - estrelas de sabedoria e XP até o próximo nível;
  - para o leitor de tela, uma frase só.
- **Tabuleiro:** cada peça com personalidade tem o rosto do temperamento modulado pelo humor.

**Balão de fala (passo 49).** O papel é claro, com contorno de nanquim, cantos redondos de 14 dp e o mesmo rabicho do balão da promoção. O texto fica no corpo médio, centralizado, em até 3 linhas. O balão aparece sobre a cabeça da peça que fala, e só um por vez. Captura de referência: `feature/partida/src/test/screenshots/balao-de-fala.png`.

**Primeira partida guiada (passo 52).** Na primeira partida, cinco peças do jogador se apresentam no balão de fala:
- o rei: as peças têm opinião;
- o cavalo de g1: a confiança;
- o peão de e2: a recusa;
- a dama: a dica;
- o rei de novo: o rosto e a barra.

Tocar no balão avança. Na faixa sob o tabuleiro fica o botão compacto "Pular apresentação (n de 5)". Enquanto o guia fala, o tabuleiro espera. O balão tem até 4 linhas.

**Tela do exército (passo 54; carrossel aprovado em 01/12/2026, `wireframe-exercito.jpg`).**
- **No topo:** o título, o histórico resumido (partidas, vitórias, empates e derrotas) e a moral em azul caneta.
- **Carrossel** (`CarrosselDoExercito`), para não empilhar 16 fichas: as peças na ordem do elenco, a escolhida no centro, num retrato maior com contorno dourado, e as vizinhas menores e mais apagadas dos lados. Muda de peça ao deslizar, ao tocar numa vizinha ou nas setas ‹ › (48 dp, com rótulo para o leitor de tela). Os pontinhos embaixo mostram a posição; o leitor de tela diz "Cavalo, cavalo-g1, 8 de 16".
- **A ficha da peça escolhida**, num cartão de papel com contorno de nanquim, muda com o carrossel (o leitor de tela anuncia a troca):
  - nome, e o do elenco entre parênteses se foi renomeado;
  - identidade, sotaque e temperamento em azul caneta;
  - confiança em barra na cor da faixa, com o rótulo do humor;
  - estrelas de sabedoria em ouro e o XP;
  - visual Clássica/Bruxaria e o botão "Renomear";
  - a dica "Toque numa peça do carrossel ou deslize para ver as outras."
- **No fim:** "Visual de todo o exército", "Reiniciar exército", que pede confirmação, e "Menu".
- **Captura de referência:** `feature/exercito/src/test/screenshots/tela-do-exercito.png`.

**Resumo da partida (passo 44).** Fica no cartão de resultado, abaixo do placar (`ResumoDaPartidaTela`):
- a fala de encerramento em itálico, com o nome de quem fala em azul caneta;
- a moral antes e depois, em verde quando sobe e em vermelho quando cai;
- cada subida de nível em ouro, com estrela;
- a lista das peças, com retrato pequeno no rosto do fim, nome, confiança de antes e de depois (na mesma regra de cor) e XP ganho em ouro. A peça capturada leva a marca "capturada". A lista rola numa altura fixa, e os botões ficam à vista.
- Para o leitor de tela, cada peça é uma frase só.
- No modo local há um resumo por exército, com a cor no título.
- **Espaço:** o espaço entre os blocos ficou mais curto para tudo caber sem rolar no `Pixel_7`; a tela rola em aparelhos baixos ou com fonte grande.
- **Tabuleiro parado:** o conteúdo é alinhado pelo topo e a faixa tem sempre um espaço reservado. Antes, ao aparecer o painel da peça ou a faixa, o tabuleiro centralizado pulava sob o dedo do jogador; achado no emulador.
- **Captura de referência:** `feature/partida/src/test/screenshots/painel-da-peca.png`.
- **Fora da v1 ou para depois:** o balão de fala sobre o tabuleiro chega com as falas (passo 46), e o botão "Voz" fica fora da v1 (sem voz, ADR-007). O aviso de recusa é a faixa escura.

Cores de apoio, usadas só na interface e com moderação: amarelo `#D4A63A` (seleção, XP, estrelas, Dica), vermelho `#B9533F` (confiança baixa, captura) e verde `#6E9A5B` (confiança alta, reservado).

Os nomes ("Galopante", "Arquimago") e os números são só exemplos; desde o passo 57 as peças se chamam pelo tipo ("Cavalo"). Os textos reais vão para `strings.xml` e para o banco de falas.

## Fim de partida (passo 26)
O resultado aparece num cartão claro com contorno de nanquim, sobre a tela escurecida: os dois reis lado a lado reagem ao fim (quem venceu ergue os braços e sorri, quem perdeu fica cabisbaixo, no empate os dois ficam de mãos na cintura, sem graça), título em Kalam, motivo em azul caneta e placar em Shantell Sans. Diálogos de desistir e de empate usam o mesmo cartão (`DialogoXadrezBruxo`), nunca o `AlertDialog` padrão. Referências: `feature/partida/src/test/screenshots/resultado-*.png`.

## Inspiração

Vídeo curto "A peça mais importante é a mais inútil" (YouTube Shorts, canal @RafaellaTuma, 62 s), analisado em 02/11/2026 por quadros capturados. **Usamos o estilo como inspiração; não copiar personagens, cenas, piadas nem a assinatura da autora.**

### O que o vídeo faz (visual)
- Cartum desenhado à mão: contorno de nanquim escuro, levemente tremido.
- Fundo de papel creme texturizado; paleta quase monocromática.
- Tabuleiro cinza e off-white em perspectiva, sem moldura. No XadrezBruxo trocamos essa perspectiva pela vista de cima, por causa do modo de 2 jogadores.
- Peças bege (as escuras, cinza-chumbo) com sombra chapada de um lado.
- Rostos muito expressivos: olhos grandes e saltados, sobrancelhas fortes, bocas exageradas; mãos brancas tipo luva; rei com bigode e barba brancos.
- Textos na tela curtos, em letras de forma azuis, acompanhando a fala.
- Exagero cômico (grito, saco de dinheiro) e cenas fora do tabuleiro (piquenique diante de um castelo).

### Tom (pelos textos na tela)
Sátira: peças conversam como pessoas, com deboche e drama exagerado; frases curtas e de efeito. **O áudio não foi analisado** (não foi possível ouvir nem obter legendas); falta descrever narração, ritmo e vozes — ver [doc 06](06-dialogos-voz.md).

## Guia de estilo (extraído do wireframe)

### Paleta
| Uso | Cor |
|---|---|
| Papel (fundo) | `#EEEAE0` + textura de ruído |
| Tinta (contornos, texto principal) | `#2A2420` |
| Texto de destaque / fala | `#2C4A7A` (azul caneta) |
| Casa clara / escura | `#F5F2EB` / `#A8A49E` |
| Peça branca: luz / sombra | `#E3D3B8` / `#C8B391` |
| Peça preta: luz / sombra | `#7A7068` / `#5C544D` |
| Olhos, mãos, bigode, balões | `#FBF8F1` |
| Texto em ouro / verde / vermelho (passo 57) | `#7D5C14` / `#46703A` / `#A3412E` |

Os tons de apoio (ouro `#D4A63A`, verde `#6E9A5B`, vermelho `#B9533F`) ficam para barras, estrelas desenhadas e destaques. **Texto** colorido usa os tons escurecidos da última linha (`OuroTexto`, `VerdeTexto`, `VermelhoTexto`), que têm contraste AA (≥ 4,5:1) sobre o papel e os cartões. O `ContrasteTest` do `:core:ui` confere isso.

### Traço e sombreamento
- Contorno de 3 px (na escala de uma casa = 100 unidades), juntas e pontas arredondadas.
- Efeito "feito à mão": deslocamento por ruído (`feTurbulence` + `feDisplacementMap`, escala ~3,5).
- Sombra chapada (cel shading): 60 % luz à esquerda, 40 % sombra à direita, corte seco.
- Sombra de contato elíptica e translúcida sob cada peça.

### Enquadramento
- **Vista de cima, neutra:** o tabuleiro é um quadrado de verdade, com casas iguais e sem afunilar. Assim nenhum lado fica favorecido, o que importa no modo de 2 jogadores no mesmo aparelho (RF-12).
- **Peças em pé**, como figuras de papel sobre a mesa. Ficam apoiadas perto da borda de baixo da casa (`APOIO = 0.1`) e a cabeça avança sobre a casa de trás. O volume vem da espessura da borda frontal e das sombras de contato.
- Peças a 75 % da escala da casa (`ESC`), para que as coroas da primeira fileira não cubram os rostos dos peões logo atrás. Desenho de trás para a frente (fileira 8 → 1).
- Parâmetros no HTML: `CASA` (lado da casa em px), `X0`/`Y0` (canto superior esquerdo do tabuleiro). Wireframe do tabuleiro: casa de 118 px em 1080×1350. Tela de partida: casa de 124 px em 1080×2400.
- No modo de 2 jogadores, quando a opção de girar o tabuleiro estiver ligada (RF-12), o tabuleiro inverte e as peças continuam em pé, viradas para quem está jogando.
- Retrato 4:5 (1080×1350). Título manuscrito no canto superior esquerdo; coordenadas a–h na borda frontal e 1–8 na lateral esquerda.
- Título manuscrito no canto superior esquerdo; coordenadas a–h na borda frontal e 1–8 na lateral esquerda.

### Personagens (posição inicial)
| Peça | Forma | Personalidade no rosto |
|---|---|---|
| Peão | pequeno, cabeça redonda, braços curtos | varia por peão; o de e2 é o "medroso" que sempre vai na frente (suor, mãos para cima) |
| Torre | ameias, tijolos riscados | brancas tranquilas (mãos na cintura), pretas emburradas |
| Cavalo | cabeça de perfil com crina escura, olha para o centro | presunçoso / desconfiado |
| Bispo | mitra com fenda | pálpebras caídas: o sábio sonolento |
| Dama | coroa de pontas com bolinhas, cílios | confiante |
| Rei | coroa com cruz, bigode e barba brancos | branco nervoso (sorriso de dentes); preto arrogante |

Regra geral: **pretas emburradas, brancas simpáticas**; a direção do olhar varia (semente fixa) para dar vida ao conjunto.

### Peças no app (passo 19)
O desenho de `visual/pecas.js` foi portado para `core/ui/src/main/kotlin/ui/pecas/`:
- `montarDesenho(figura, lado, expressao)` monta as formas uma vez, com os **mesmos caminhos SVG** de `pecas.js` (lidos pelo `PathParser` do Compose); `DrawScope.desenharPeca` pinta com a sombra de contato, a 75 % da casa; `PecaXadrezBruxo` é o componente avulso.
- `FiguraPeca`, `LadoPeca` e `Expressao` (olhar, sobrancelha, boca, pose, pálpebra, suor) são do `:core:ui`, sem depender das regras. `Expressao.doWireframe` dá as expressões da posição inicial do wireframe.
- Cel shading 60/40 por forma, como os gradientes `gB`/`gP` do SVG. Cores novas em `CoresXadrezBruxo` (`PecaBrancaLuz`, `PecaPretaSombra`, `Crina…`, `Barba`, `Suor`, `SombraDeContato`).
- **Tremido:** o Compose não tem `feDisplacementMap`. `Tremido.kt` desloca cada ponto do caminho por um campo suave e fixo (±1,3 unidade, ondas de 25 a 90 unidades), parecido com o filtro do wireframe; retas são subdivididas para ondular. Calculado na montagem, não a cada quadro.
- Capturas de referência (Roborazzi) em `core/ui/src/test/screenshots/`: `galeria-de-pecas.png` (as 12 peças) e `expressoes-extremas.png`. O CI compara com 1 % de tolerância; depois de mudar a arte com aprovação, regrave com `.\gradlew.bat :core:ui:recordRoborazziDebug`.

### Tabuleiro no app (passo 20)
`core/ui/src/main/kotlin/ui/tabuleiro/`:
- `Tabuleiro(pecas, girado)` ocupa a largura disponível e calcula a altura. A geometria do wireframe vem em casas: margem lateral de 68/118 casa (os números ficam nela), 0,6 casa acima da 8ª fileira para as coroas, borda frontal de 26/118 casa estreitando 4/118 de cada lado. Em 1080 px de largura a casa dá 118 px, como no wireframe.
- `GeometriaTabuleiro` diz onde fica cada casa e onde a peça se apoia (`APOIO_PECA`), e `casaEm(ponto)` dá a casa tocada (base do passo 21). Com `girado`, as pretas ficam embaixo e as peças continuam em pé.
- Peças desenhadas de trás para a frente; os cavalos da metade direita viram para o centro. Contorno e borda com o mesmo tremido das peças; coordenadas em Kalam, no tamanho proporcional à casa.
- `posicaoInicialDoWireframe()` reproduz a posição do wireframe com os mesmos olhares e humores, porque repete o `rnd()` (mulberry32, semente 42) de `pecas.js` na mesma ordem. Serve para prévias e capturas até a personalidade escolher as expressões.
- Capturas: `tabuleiro-wireframe-1080x1350.png` (comparar com `visual/wireframe-tabuleiro.jpg`), `tabuleiro-celular-5pol.png`, `tabuleiro-tablet-7pol.png` e `tabuleiro-girado.png`. O fundo de papel com manchas fica com a tela da partida (passo 25); os balões, com as falas.

### Interação no tabuleiro (passo 21)
- `DestaquesTabuleiro` com as cores de `visual/wireframe-partida.html`: seleção em ouro a 55 % com contorno; destinos como bolinhas de nanquim a 50 % (raio 0,14 casa), sob as peças; captura com anel vermelho tracejado (0,92 casa, cantos de 0,12), sobre as peças; último lance em azul caneta a 22 %. Captura de referência: `tabuleiro-destaques.png`.
- Toque na casa ou arrasto (a peça segue o dedo, erguida 0,35 casa). O tabuleiro só avisa os gestos; quem decide é `SelecaoDeLance` em `:feature:partida`. Toque inválido não faz nada. Vibração leve (`HapticFeedbackType.Confirm`) ao mover.
- Seleção e destinos ficam também na semântica (`CasaSelecionadaNoTabuleiro`, `DestinosNoTabuleiro`), para acessibilidade e testes de UI.

### Animações (passo 22)
- Lance: a peça desliza da origem ao destino em 220 ms (`FastOutSlowInEasing`); no roque a torre anda junto; a peça capturada cai tombando 24° e some, com a expressão `Expressao.SUSTO` (olhos para cima, boca em O). Lance feito arrastando não desliza de novo.
- Seleção: pulinho de 0,12 casa em 180 ms.
- Tudo com no máximo 250 ms e desligável ("Reduzir animações" nas configurações, passo 55). O Compose também respeita a opção "remover animações" do sistema.
- Desempenho: casas, moldura e cada desenho de peça ficam em camadas na GPU (`Camadas.kt`) e só são regravados quando mudam; a cada quadro só se posicionam as camadas. Captura do meio do lance: `tabuleiro-lance-no-meio.png`. Quadros medidos no doc 09.

### Promoção (passo 23)
- `SeletorPromocao`: balão claro com contorno de nanquim e as quatro peças (dama, torre, bispo, cavalo) desenhadas na cor de quem promove, cada uma com alvo de toque de 48 dp e nome para leitores de tela (`core/ui/src/main/res/values/strings.xml`).
- Fica sobre a casa de promoção: abaixo dela quando a casa está na metade de cima da tela, acima quando está na de baixo, sempre dentro do tabuleiro; um rabicho, como nos balões de fala, aponta para a casa. Captura: `tabuleiro-promocao.png`.
- Tocar no tabuleiro com o balão aberto fecha o balão sem jogar (o peão continua selecionado).

### Skins (passo 56)
- **Skin** muda só os enfeites. Formas, expressões, traço tremido, cel shading 60/40 e **as cores** continuam as do wireframe: peças brancas e pretas e o tabuleiro padrão (decisão do responsável, 21/11/2026).
  - **Clássica:** a do wireframe.
  - **Bruxaria:** estrela dourada de cinco pontas no corpo (na torre, no lugar dos tijolos) e o peão com chapéu de bruxo de ponta caída e faixa dourada, na cor da peça. O chapéu é desenhado antes do rosto, para as sobrancelhas ficarem por cima da aba.
- **Tabuleiro:** só o tema do wireframe (Papel) na v1; os temas de tabuleiro (RF-43, desejável) ficaram de fora.
- Capturas de referência: `core/ui/src/test/screenshots/galeria-bruxaria.png` e `tabuleiro-bruxaria.png`.
- A skin é escolhida por peça ou para o exército inteiro na tela do exército. Na partida, só o exército do perfil (contra a IA) veste as skins.

### Acessibilidade (passo 57, RNF-14)
- **Leitor de tela no tabuleiro:** cada uma das 64 casas é um item (`CasasParaOLeitor`) que diz a coordenada, a peça (com o apelido, se o jogador deu um) e o estado. Exemplo: "e2, peão branco, selecionada". Tocar duas vezes faz o mesmo que tocar na casa, então dá para jogar com o TalkBack. Os itens ficam por cima do desenho sem receber o toque do dedo.
- **Accessibility Scanner** (passo 57, moto g54): faixa de lances vazia com rótulo, painel da peça e linhas do resumo lendo os textos que mostram, peças do mesmo tipo separadas pela casa de origem para o leitor de tela, e cada ficha do exército como um item só.
- **Contraste:** texto colorido nos tons da paleta acima.
- **Fonte grande:** as telas que rolam seguem a fonte do sistema inteira, e os botões quebram a linha em vez de cortar. A tela da partida não rola, porque rolar brigaria com o arrasto das peças. Nela, a fileira de ações e o painel da peça seguem a fonte até 130 % (`FonteLimitada`), e o texto dos botões ainda encolhe para caber. Capturas a 200 %: `painel-da-peca-fonte-200.png` e `tela-do-exercito-fonte-200.png`.
- **Exceção aceita:** as casas do tabuleiro têm uns 40 dp num celular de 411 dp, abaixo dos 48 dp do Accessibility Scanner. Oito casas de 48 dp mais as margens não cabem na largura de um celular. O tabuleiro também aceita arrastar.

### Ícone do app
**Atual: o tabuleiro com o peão**, aprovado pelo responsável em 05/12/2026 (opção B de quatro propostas com tabuleiro): um canto de tabuleiro 4×4 visto de cima, com o contorno de nanquim e a borda da frente espessa, nas cores das casas, e um peão branco sorridente de pé numa casa, sobre o papel. Diz "xadrez" de cara e mantém a ideia das peças com personalidade. O anterior, de 28/11/2026, era o peão bruxo (peão com o chapéu da skin Bruxaria sobre um canto de tabuleiro 2×2).
- **Ícone adaptável** (`minSdk` 26, sem PNG por densidade): `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` com `drawable/ic_launcher_fundo.xml` (o papel), `ic_launcher_frente.xml` (tabuleiro e peão) e `ic_launcher_monocromatico.xml` (ícones temáticos do Android 13+: só o tabuleiro, com as casas escuras cheias e o contorno; o peão em cima das casas de uma cor só viraria um borrão).
- **Fonte única:** `docs/visual/icone/gerar_icone.py` (Python, biblioteca padrão), com as formas do peão do `pecas.js`. Mudou o desenho? Rode `python docs\visual\icone\gerar_icone.py` e confira no emulador. Não edite os XML à mão.
- **Enquadramento:** o tabuleiro tem os cantos a menos de 30 unidades do centro do quadro de 108, porque o launcher do Pixel recorta além do miolo de 72 (visto com o ícone anterior). No emulador, o ícone aparece inteiro no recorte redondo.
- **Sombreado sem gradiente:** a cor clara inteira e a sombra num grupo recortado a 60 % da largura. Com gradiente (`<aapt:attr>`), o launcher do emulador deixou de desenhar o contorno.
- **Play:** `docs/visual/icone/icone-play.svg` (512 px, quadro inteiro); o PNG da ficha sai dele no passo 60. Captura no launcher: `capturas/icone-launcher.png`.

### Falas
Balões brancos com contorno de tinta, fonte manuscrita, no máximo duas linhas curtas. Exemplos usados no wireframe (ainda não estão no banco de falas):
- Rei preto: "Ninguém encosta em mim. Literalmente."
- Peão de e2: "Por que eu sempre vou na frente?!"

## Pendências
- Analisar o áudio do vídeo de referência (tom de voz) e refletir no [doc 06](06-dialogos-voz.md).
- Peças da última fileira ficam pequenas: definir zoom/câmera da tela de jogo no app.
- Mãos ainda são círculos; desenhar luvas.
- ~~Fonte do app~~: decidido em 05/11/2026. **Kalam** (títulos, balões, falas) + **Shantell Sans** (botões, números, painéis), ambas OFL, embutidas em `core/ui/src/main/res/font`, com as licenças em `res/raw`. Comparação em [`visual/comparacao-fontes.jpg`](visual/comparacao-fontes.jpg). Os wireframes ainda usam Segoe Print; no app vale a Kalam.
- ~~Licença da arte~~: decidido em 21/11/2026 (Q2). A arte é código do projeto e segue a GPLv3.
- ~~Decidir como levar o estilo ao app~~: passo 19, Compose `Canvas` com os caminhos deste SVG (ver "Peças no app"). Ilustrações finais por artista continuam possíveis, trocando só `DesenhoPeca`.

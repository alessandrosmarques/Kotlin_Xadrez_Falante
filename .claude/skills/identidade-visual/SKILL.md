---
name: identidade-visual
description: Guia visual do XadrezBruxo — wireframe aprovado, paleta, traço de cartum à mão, perspectiva do tabuleiro quadrado e personalidade no rosto de cada peça. Use antes de desenhar telas, peças, ícones, balões ou animações (Compose/Canvas, VectorDrawable, SVG) e ao revisar se algo visual segue o wireframe.
---

# Identidade visual

Fonte da verdade: [`docs/13-identidade-visual.md`](../../../docs/13-identidade-visual.md) e o wireframe aprovado [`docs/visual/wireframe-tabuleiro.jpg`](../../../docs/visual/wireframe-tabuleiro.jpg). Abra a imagem antes de começar. As peças são desenhadas em `docs/visual/pecas.js`: copie formas e cores de lá, não invente outras. A tela de partida tem o seu próprio wireframe, `docs/visual/wireframe-partida.jpg`, com a ordem dos blocos e as cores de apoio da interface (amarelo para seleção, vermelho para confiança baixa).

## Resumo obrigatório
- **Estilo:** cartum à mão. Contorno de nanquim `#2A2420` (3 unidades numa casa de 100), pontas e juntas arredondadas, leve tremido.
- **Fundo:** papel `#EEEAE0` com textura.
- **Tabuleiro:** casas `#F5F2EB` e `#A8A49E`, sem moldura, com borda frontal espessa. **Vista de cima, neutra:** quadrado de verdade, sem perspectiva, para não favorecer nenhum dos dois jogadores. As peças ficam em pé, apoiadas perto da borda de baixo da casa, e são desenhadas da fileira de trás para a da frente.
- **Peças:**
  - cel shading 60/40 com corte seco;
  - brancas `#E3D3B8`/`#C8B391`, pretas `#7A7068`/`#5C544D`;
  - olhos, mãos e balões em `#FBF8F1`;
  - escala de 75 % da casa;
  - sombra de contato elíptica.
- **Personalidade:** pretas emburradas, brancas simpáticas. O bispo tem pálpebras caídas (sábio). O rei tem bigode e barba, e o branco é nervoso. O olhar de cada peça varia (semente fixa).
- **Texto:** **Kalam** em títulos, balões e falas; **Shantell Sans** em botões, números e painéis (OFL, em `core/ui/res/font`). Tinta para títulos e azul caneta `#2C4A7A` para destaque. Balões com no máximo duas linhas curtas.
- **No código:** use `XadrezBruxoTheme`, `CoresXadrezBruxo`, `Medidas`, `EstiloBalao` e `BotaoXadrezBruxo` do `:core:ui` (pacote `...xadrezbruxo.ui`).

## Regras
- Nada de visual genérico (glifos Unicode, peças 3D realistas): essa opção já foi rejeitada.
- A referência é o estilo de um vídeo de @RafaellaTuma. **Não copie** personagens, cenas, piadas nem a assinatura da autora.
- Textos de UI vão em `strings.xml` e falas no banco JSON (doc 06), nunca fixos no desenho.
- A fonte do app precisa de licença livre (OFL) e compatível com GPLv3.

## Conferir o resultado
Regerar o wireframe após mudar o HTML (PowerShell, na raiz do projeto):
```powershell
.\docs\visual\renderizar.ps1
.\docs\visual\renderizar.ps1 -Html docs\visual\wireframe-partida.html -Jpg docs\visual\wireframe-partida.jpg -Largura 1080 -Altura 2400
```
Para telas do app, gere uma captura (emulador ou preview do Compose) e compare lado a lado com o wireframe. Diferenças de paleta, traço ou proporção precisam de justificativa ou de aprovação do responsável.

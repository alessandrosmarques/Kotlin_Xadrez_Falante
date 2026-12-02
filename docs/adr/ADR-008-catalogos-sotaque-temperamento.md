# ADR-008 — Sotaques e temperamentos em catálogos independentes

- **Status:** aceito
- **Data:** 04/11/2026

## Contexto
Cada personagem tem nome, sotaque e temperamento fixos por casa de origem (Q1). O responsável quer que sotaques e temperamentos sejam **bases independentes**, para incluir novos itens no futuro (mais sotaques, novos temperamentos, personagens de skins ou de expansões) sem reescrever personagens nem código.

## Decisão
1. **Três arquivos de dados**, em `core/personalidade/src/main/resources/catalogo/`:
   - `sotaques.json`: catálogo de sotaques;
   - `temperamentos.json`: catálogo de temperamentos;
   - `elenco.json`: os 16 personagens iniciais, cada um apontando para **um** `sotaqueId` e **um** `temperamentoId`.
2. **Ids estáveis** em kebab-case sem acento (`gaucho`, `orgulhoso-desconfiado`). Um id nunca é reaproveitado; um item obsoleto ganha `"ativo": false` em vez de ser apagado, porque perfis salvos e falas podem apontar para ele.
3. **Sotaque** descreve *como a peça fala*: nome de exibição, descrição, vocabulário típico e, no futuro, parâmetros de voz (tom, velocidade, locale).
4. **Temperamento** descreve *como a peça se comporta na fala e no rosto*: nome de exibição, descrição, expressão base do rosto (sobrancelha, boca, olhar) e tags de estilo de fala (`exagerado`, `formal`, `medroso`…). **Não altera números de balanceamento**: confiança, recusa e XP seguem o mesmo modelo para todos (regra do doc 05).
5. **Falas continuam organizadas por sotaque** (ADR-007). Uma fala pode ter o campo opcional `temperamentos: [ids]`. Na seleção, as falas do sotaque que combinam com o temperamento do personagem têm preferência, e as falas gerais do sotaque são a reserva. O formato do id da fala não muda.
6. **Expressão do rosto** = expressão base do temperamento, modulada pelo humor atual (confiança efetiva). Exemplo: o "medroso" com confiança alta sorri nervoso; com confiança baixa, sua.
7. **Validação no CI:**
   - todo `sotaqueId`/`temperamentoId` do elenco e das falas existe no catálogo;
   - ids são únicos e no formato certo;
   - todo sotaque ativo tem falas para todas as situações.

## Consequências
- Novo sotaque: entrada em `sotaques.json` + arquivo de falas `falas/<idioma>/<id>.json`. Novo temperamento: entrada em `temperamentos.json` (e, se quiser, falas marcadas com ele). Nenhuma mudança de código.
- Personagens futuros (skins, expansões, exército da IA com personalidade) reutilizam os catálogos.
- Nomes de exibição dos catálogos são texto de jogo, não UI: ficam no JSON por idioma, não em `strings.xml`. A i18n troca o arquivo pelo idioma.

## Atualização (01/12/2026, playtest do passo 57)
Decisão do responsável: as peças **não têm mais nome próprio**. O `nome` de cada personagem no `elenco.json` passou a ser o tipo da peça (Rei, Dama, Torre, Bispo, Cavalo, Peão), e o carregador aceita nomes repetidos. Sotaque, temperamento e o id por casa de origem continuam como acima, e o jogador ainda pode dar um apelido na tela do exército (passo 54). O leitor de tela não repete o tipo ("e2, peão branco"); só lê o apelido, quando houver.

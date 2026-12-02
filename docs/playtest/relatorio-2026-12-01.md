# Relatório do playtest da v1 (passo 57) — 01/12/2026

Conduzido pelo responsável com **5 pessoas**, no moto g54 5G (Android 15), com a versão otimizada (`benchmarkRelease`, R8 e Baseline Profile) instalada e os dados do app limpos entre as sessões. As fichas individuais ficaram com o responsável; este relatório registra o resultado que ele repassou.

## Resultado
- **Uma única observação:** não é preciso dar nomes próprios às peças. Elas devem se chamar pelo próprio tipo: Rei, Dama, Torre, Bispo, Cavalo, Peão.
- **Nenhum critério de ajuste do roteiro foi acionado:** o responsável não relatou incômodo com as recusas, as dicas, o ritmo, os balões ou o nível da IA.
- **Números por pessoa** (recusas, dicas, notas de 1 a 5): não registrados neste relatório.

## Ajustes
| Observação | Ajuste | Onde |
|---|---|---|
| Nomes próprios das peças desnecessários | O `nome` de cada personagem passou a ser o tipo da peça. O carregador aceita nomes repetidos. A apresentação ganhou o artigo de quem fala ("Sou o Rei", "Sou a Dama"). O leitor de tela não repete o tipo ("e2, peão branco") e só lê o apelido, quando houver. O apelido opcional na tela do exército continua (decisão do responsável). | `elenco.json`, `CarregadorDeCatalogos`, `strings.xml` da partida, `CasasParaOLeitor`, ADR-008, doc 05 §1.2, habilidade do Copilot Studio |

## Para observar depois
- O balão de fala sobre o tabuleiro fecha com o toque seguinte, e o lance não sai (visto na revisão do passo 59). O responsável preferiu observar antes de mudar; no playtest, ninguém reclamou disso.

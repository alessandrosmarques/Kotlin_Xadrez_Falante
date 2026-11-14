# ADR-010 — Stockfish 15.1 com avaliação clássica, sem rede NNUE

- **Status:** aceito
- **Data:** 14/11/2026

## Contexto
O passo 29 fixa a versão do Stockfish (doc 07). A rede neural NNUE precisa ir dentro do app, porque ele não pode baixar nada (regra 5, sem `INTERNET`), e o RNF-07 limita o download a 30 MB por ABI. O doc 07 deixava para o M2 decidir entre a rede embutida e a rede em `assets`.

Medido em 14/11/2026, com `gzip -9` como estimativa da compactação do APK:

| Versão | Rede NNUE | Bruta | Compactada | Cabe nos 30 MB? |
|---|---|---|---|---|
| 19 (set/2026, a atual) | `nn-1a298aa575a0` | 98,5 MB | 78,9 MB | não |
| 15.1 (dez/2022) | `nn-ad9b42354671` | 47,0 MB | 26,7 MB | por pouco, sem folga para o resto do app |
| 12 (set/2020) | `nn-82215d0fd0df` | 21,0 MB | 11,8 MB | sim |
| 15.1 sem a rede | — | binário de 0,5 a 0,7 MB | — | com folga |

A partir da 16, o Stockfish não tem mais avaliação clássica: sem a rede ele não joga.

## Decisão
Usar o **Stockfish 15.1**, a última versão com avaliação clássica, compilado **sem a rede embutida** (`NNUE_EMBEDDING_OFF`). A única mudança na fonte é o padrão da opção `Use NNUE`, que passa de `true` para `false`; sem ela, o motor sairia no primeiro `go` procurando a rede. A mudança é feita pelo `third_party/stockfish/build.ps1` e registrada no `LEIA-ME.md` da pasta (GPLv3 §5a). A escolha foi do responsável, entre três opções (19 mudando o RNF-07, 12 com a rede pequena, 15.1 sem a rede).

## Consequências
- O motor ocupa menos de 1 MB por ABI, e o RNF-07 sobra quase todo para arte e falas.
- A força continua muito acima de qualquer jogador humano casual. No emulador `x86_64`, chega à profundidade 14 em 0,45 s. As dicas e o CPL (doc 07 §5) usam a avaliação clássica, boa o bastante para classificar lances como bons, imprecisos ou erros.
- A versão é de 2022 e não recebe mais correções. Se aparecer bug no motor, o caminho é trocar de versão (outro ADR), não corrigir a fonte.
- `UCI_Elo` vai de 1350 a 2850 nesta versão: os níveis do doc 07 §4 (1400 a 2400) cabem; a calibração fina fica para o passo 31.
- O cliente UCI (passo 30) não precisa mandar `Use NNUE`, mas não deve ligá-la: não existe rede no aparelho.

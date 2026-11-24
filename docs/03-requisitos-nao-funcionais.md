# 03 — Requisitos não funcionais

| ID | Categoria | Requisito | Como medir |
|---|---|---|---|
| RNF-01 | Plataforma | Android 8.0+ (`minSdk 26`), `targetSdk` = exigência vigente da Play Store, `compileSdk` mais recente estável. | Configuração Gradle |
| RNF-02 | Plataforma | ABIs: `arm64-v8a`, `armeabi-v7a`, `x86_64` (emulador). Distribuição em AAB (a Play entrega só a ABI do aparelho). | Inspeção do AAB |
| RNF-03 | Desempenho | UI a 60 fps nas animações do tabuleiro em aparelho intermediário. | Macrobenchmark / Perfetto |
| RNF-04 | Desempenho | Lance da IA ≤ 2 s no nível máximo e ≤ 0,5 s nos níveis baixos; dica ≤ 1 s. | Teste instrumentado com relógio |
| RNF-05 | Desempenho | Partida em andamento nunca bloqueia a thread principal; o motor roda em processo próprio. | StrictMode em debug |
| RNF-06 | Desempenho | Inicialização a frio ≤ 1,5 s até o menu. | Macrobenchmark `StartupTimingMetric` |
| RNF-07 | Tamanho | Download pela Play ≤ 30 MB por ABI. O motor (Stockfish 15.1 sem NNUE, ADR-010) ocupa menos de 1 MB por ABI. | Play Console / `bundletool` |
| RNF-08 | Offline | 100% das funções do MVP sem internet. O app **não** pede a permissão `INTERNET`. | Manifest mesclado |
| RNF-09 | Privacidade | Nenhum dado pessoal coletado, nenhum SDK de analytics/anúncios. Dados ficam só no aparelho. | Data Safety da Play: “nenhum dado coletado” |
| RNF-10 | Confiabilidade | Estado salvo a cada lance; matar o app no meio da partida não perde lances nem XP. | Teste instrumentado |
| RNF-11 | Confiabilidade | Se o processo do motor morrer, ele é reiniciado e a partida segue. | Teste de falha injetada |
| RNF-12 | Determinismo | Toda lógica de personalidade é determinística dada a semente da partida (reprodutível em teste e em desfazer). | Testes unitários |
| RNF-13 | i18n | Nenhum texto fixo no código: `strings.xml` para UI e banco de frases por idioma. Datas/números com `Locale`. | Lint `HardcodedText` |
| RNF-14 | Acessibilidade (básica) | Áreas de toque ≥ 48 dp, contraste AA nos textos, rótulos de conteúdo nas peças. Acessibilidade completa (TalkBack jogável) fica para depois. **Passo 57:** casas do tabuleiro com descrição e ação para o leitor de tela; contraste AA; fonte grande sem cortes. Exceção: as casas do tabuleiro (≈ 40 dp no celular, doc 13). | Accessibility Scanner; checagens ATF no emulador (doc 09); `ContrasteTest` |
| RNF-15 | Manutenibilidade | Módulos `:core:*` sem dependência do Android quando possível (Kotlin/JVM puro), cobertura de testes ≥ 80% em `:core:regras` e `:core:personalidade`. | Kover |
| RNF-16 | Qualidade de código | ktlint + detekt + Android Lint sem erros no CI. | GitHub Actions |
| RNF-17 | Licença | Todo o código sob GPLv3; dependências compatíveis com GPLv3. | Revisão de licenças no CI |
| RNF-18 | Segurança | Chave de assinatura fora do repositório (segredos do GitHub); nada de segredos no código. | Revisão de PR |
| RNF-19 | Telas | Retrato em telefones (MVP). Tablets funcionam em retrato sem quebrar o layout. | Teste em emulador de tablet |

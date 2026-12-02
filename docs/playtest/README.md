# Playtest da v1 (passo 57)

Kit para o teste com **5 pessoas**. O que se quer medir:
- a frustração com as recusas;
- a clareza das dicas;
- o ritmo da partida;
- se o nível da IA combina com a pessoa (o Elo do Stockfish não é o de um jogador humano, doc 07).

Arquivos deste kit:
- **este roteiro:** como conduzir cada sessão;
- **[ficha-de-observacao.md](ficha-de-observacao.md):** uma cópia por pessoa, preenchida durante e logo depois da sessão;
- **[relatorio-modelo.md](relatorio-modelo.md):** o relatório que fecha o passo 57, com os ajustes feitos.

## Antes das sessões
1. **Aparelho:** use a versão otimizada, igual à que vai para a Play (R8 e Baseline Profile, assinada com a chave de debug), e não o APK de debug: desde o passo 58 o debug traz o LeakCanary, que põe o ícone "Leaks" e notificações no aparelho. Com o celular conectado pelo USB:
   ```powershell
   .\gradlew.bat :app:assembleBenchmarkRelease
   & "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\benchmarkRelease\app-benchmarkRelease.apk
   ```
2. **Estado do app:** comece cada pessoa com o app limpo, para que ela veja a primeira partida guiada. Num celular, basta *Configurações do Android → Apps → XadrezBruxo → Armazenamento → Limpar dados*. No emulador:
   ```powershell
   & "$env:ANDROID_HOME\platform-tools\adb.exe" shell pm clear io.github.alessandrosmarques.xadrezbruxo
   ```
3. **Sons:** volume baixo; as falas ainda não têm áudio na v1.
4. **Perfis:** crie no menu um perfil com o nome de cada pessoa ("Jogando: …"). Assim o exército de uma pessoa não passa para a outra.
5. **Perfil das pessoas:** procure misturar o nível de xadrez:
   - quem só sabe mexer as peças;
   - quem joga às vezes;
   - pelo menos uma pessoa que joga com frequência.
6. **Uma pessoa com fonte grande:** em uma das sessões, use o aparelho com a fonte do sistema em 130 % ou mais (*Configurações → Tela → Tamanho da fonte*).

## Durante a sessão (25 a 35 minutos)
**Fale pouco.** Explique só: "é um xadrez em que as peças têm opinião; jogue como quiser e pense em voz alta". Não ensine o app. Se a pessoa travar por mais de 1 minuto, ajude e anote em que ponto travou.

1. **Primeira partida contra a IA no nível Aprendiz**, de brancas, sem relógio. É ela que mostra a primeira partida guiada. Deixe a pessoa decidir se lê ou pula a apresentação.
2. **Observe e anote na ficha, com o número do lance quando der:**
   - cada recusa: o que a pessoa disse ou fez (riu, reclamou, tentou de novo com a mesma peça, desistiu da jogada);
   - cada vez que pediu dica, e se seguiu a dica;
   - momentos de espera, como a IA demorando ou o balão tapando a peça;
   - toques que não fizeram o que a pessoa esperava.
3. **Segunda partida:** a pessoa escolhe o nível e o relógio. Anote o que escolheu e se se arrependeu.
4. **Para encerrar:** peça que a pessoa abra "Seu exército" e diga o que entendeu da tela, sem ajuda.

## Depois da sessão (5 minutos)
Faça as perguntas da ficha na ordem, sem sugerir respostas. As notas vão de 1 a 5.

## Depois das 5 sessões
1. Junte as fichas e preencha o [relatorio-modelo.md](relatorio-modelo.md).
2. **Critérios de ajuste** (podem ser revistos antes de começar):
   - **Recusas:** se 2 ou mais pessoas derem nota ≤ 2 em "as recusas foram justas" ou abandonarem a partida por causa delas, as recusas precisam de ajuste. O ajuste é nos números do `balanceamento.json` (probabilidade base, limite por lances), com a simulação do doc 05 §2.6, nunca nas regras FIDE.
   - **Dicas:** nota média < 3 em "as dicas ajudaram" leva à revisão do texto das dicas e do alcance por nível.
   - **Ritmo:** se 2 ou mais pessoas acharem que o computador demora, ou que os balões atrapalham, o ajuste é no tempo de pensamento do nível ou na duração dos balões.
   - **Nível da IA:** se quem só sabe mexer as peças perder feio para o Aprendiz, o Aprendiz fica mais fraco.
3. Mande as fichas (pode ser foto) ou o relatório preenchido. Eu faço os ajustes, rodo a simulação e registro no Andamento.

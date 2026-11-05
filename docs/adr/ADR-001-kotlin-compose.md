# ADR-001 — Kotlin nativo com Jetpack Compose

- **Status:** aceito
- **Data:** 27/10/2026

## Contexto
O jogo é só para Android, 2D, e precisa integrar TTS, processo nativo do motor e persistência local.

## Decisão
Kotlin + Jetpack Compose, tabuleiro em Canvas do Compose, Hilt, Coroutines/Flow, Room e DataStore.

## Consequências
- Melhor integração com APIs do Android (TextToSpeech, ciclo de vida, Play).
- Sem iOS no curto prazo; a lógica em `:core:regras` e `:core:personalidade` é Kotlin puro e poderá ir para Kotlin Multiplatform no futuro.

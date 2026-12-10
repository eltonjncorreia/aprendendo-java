---
name: domain-event
description: Cria ou altera eventos assíncronos - contrato versionado, gravação no outbox, relay para Kafka, adapter Spring Events para o perfil local, consumidores idempotentes e gravação em employee_events. Use para F7, F8, F9 ou qualquer novo evento/consumidor.
---

# domain-event

## Objetivo
Garantir evento sem perda e sem "fantasma" (ADR 0002), com contrato estável (spec §6). É a parte de maior risco do
sistema: erros aqui aparecem só em produção (duplicata, perda, ordem).

## Passos
1. **Contrato**: confirmar envelope e payload na spec §6.2/6.3. Payload só com identificadores e status — nunca nome/email.
   Mudança incompatível → nova `eventVersion` + novo tópico `.vN` + ADR (`adr-writer`).
2. **Domínio**: o evento é registrado pelo aggregate (ver `domain-modeling`).
3. **Outbox**: o use case grava os eventos via port `DomainEventOutbox` na mesma transação do aggregate.
   Nunca publicar no broker dentro do use case.
4. **Relay**: `@Scheduled`, lote ≤ 100, ordem por `occurred_at`, `FOR UPDATE SKIP LOCKED` no Postgres (fallback no H2),
   marca `published_at`, incrementa `attempts` em falha. Chave Kafka = `employeeId`.
5. **Publicação**: port `EventPublisher` com `KafkaEventPublisher` (perfil `prod`) e `SpringEventPublisher` `@Async` (perfil `local`).
6. **Consumidores**: idempotentes por `eventId` (`employee_events.event_id UNIQUE`); log estruturado com `eventId`,
   `eventType`, `employeeId`, `occurredAt`; retry 3× com backoff e depois DLT.
7. **Testes**: unitário do aggregate (evento registrado / não registrado em operação idempotente); integração com
   Testcontainers cobrindo HTTP → outbox → Kafka → `employee_events`; mesmo `eventId` consumido 2× gera 1 linha;
   cadastro que falha não gera evento.

## Regras
- At-least-once é a premissa: todo consumidor precisa tolerar duplicata.
- Consumidor novo não altera código de cadastro (critério de sucesso do PRD).
- Mudou tabela? Usar `persistence-migration`.

## Conexões
Usa: `domain-modeling`, `persistence-migration`, `test-writer`. Decisão de contrato → `adr-writer`.

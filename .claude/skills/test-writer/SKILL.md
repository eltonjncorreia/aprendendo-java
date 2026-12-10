---
name: test-writer
description: Escreve testes no nível certo - unitários de domínio e use case, @WebMvcTest de controllers, integração com Testcontainers (PostgreSQL e Kafka), testes de evento e idempotência. Use em toda fatia, junto com o código, e quando a cobertura cair abaixo de 80%.
---

# test-writer

## Objetivo
Provar os critérios de aceite do PRD e as invariantes da spec, não só gerar cobertura (spec §10).

## Passos
1. Listar os critérios de aceite da fatia e as invariantes tocadas. Cada um vira ao menos um teste nomeado pelo
   comportamento: `deveRetornar409QuandoEmailJaExiste`, `naoDevePublicarEventoAoDesativarColaboradorInativo`.
2. Escolher o nível mais barato que prova o comportamento:
   | O quê | Nível |
   |---|---|
   | VO, aggregate, use case | unitário (JUnit 5 + AssertJ, fakes em memória para ports) |
   | validação HTTP, status, Problem Details | `@WebMvcTest` |
   | repositório, migration, SQL | Testcontainers PostgreSQL |
   | outbox → Kafka → consumidor | Testcontainers PostgreSQL + Kafka, aguardando com Awaitility |
3. Estrutura Given/When/Then; um comportamento por teste; tempo controlado com `Clock.fixed`.
4. Rodar `make test` (unit) ou `make verify` (tudo + cobertura) e ajustar até passar.

## Regras
- **Dados sempre sintéticos**: nomes genéricos, emails `@example.com`, centros de custo `CC-0000`…
- Integração usa banco real (Testcontainers), não H2.
- Proibido: `Thread.sleep`, testes que dependem de ordem, mock de classe de domínio, `@Disabled` sem issue/justificativa.
- Não enfraquecer asserção para o teste passar; se o código está errado, corrija o código.
- Gate: JaCoCo ≥ 80% de linhas em `domain` e `application`.

## Conexões
Chamado por: `domain-modeling`, `hexagonal-slice`, `domain-event`, `persistence-migration`.

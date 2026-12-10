> Plano versionado em 2026-12-10 19:47 (-03). Status: aprovado (pedido do humano: "implemente o outbox pattern").
> Complementa o [plano geral](2026-12-10-1213-plano-implementacao.md): antecipa a parte de eventos da Fase 4.

# Plano — Fase 2 (esqueleto) + fatia Outbox

## Contexto
O humano pediu a implementação do Transactional Outbox e perguntou se seria preciso MongoDB ou se o Kafka resolve.
Resposta registrada no [ADR 0002](../adr/0002-kafka-com-outbox.md): o outbox fica no **mesmo PostgreSQL** e na mesma
transação do dado de negócio; o Kafka é só o destino. MongoDB reintroduziria a escrita dupla.
O Outbox depende do esqueleto do projeto (Fase 2), que ainda não existia.

## Escopo
Incluído:
- Esqueleto Maven (Spring Boot 4.2, Java 21, Maven Wrapper), pacotes das quatro camadas, perfis `local` e `prod`.
- Migrations V1 (cadastros), V2 (`employee_events`), V3 (`outbox_events`).
- Testes ArchUnit das regras de camada e gate JaCoCo ≥ 80% em `domain` + `application`.
- Contratos dos eventos no domínio (`EmployeeCreatedEvent`, `EmployeeStatusChangedEvent`, `EmployeeStatus`).
- Outbox completo: append na transação, relay agendado, publicação Kafka (`prod`) ou Spring Events `@Async` (`local`),
  consumidores de auditoria (idempotente, grava `employee_events`) e de log, retry + DLT.
- Testes: unitários do relay e dos consumidores; integração com Testcontainers (PostgreSQL + Kafka).

Fora (fica para as Fases 3 e 4): aggregates `Employee`/`Department`/`Position`, VOs, use cases de cadastro, REST, Swagger.
Por isso o append no outbox é exercitado diretamente pelos testes, ainda sem endpoint.

## Decisões de implementação
- Spring Boot **4.2** em vez de 3.x (a spec dizia 3.x; a linha 3.5 já saiu do suporte gratuito). Spec atualizada.
- Relay = use case `RelayOutboxService` em `application` (testável sem Spring); agendamento e transação em `infrastructure`.
- Ordem: o relay processa em ordem de `occurred_at` e para no primeiro erro, para não inverter eventos.
- `FOR UPDATE SKIP LOCKED` ligado por propriedade (`app.outbox.skip-locked`), ativo no Postgres e desligado no H2.
- Adapters de mensageria (publicação e consumo Kafka) ficam juntos em `infrastructure.messaging`; `interfaces` fica para REST.
- Unicidade case-insensitive via colunas normalizadas (`name_key`, `title_key`), porque o H2 não tem índice funcional.
- Tabelas de infraestrutura (outbox, histórico) acessadas com `JdbcClient`; aggregates usarão JPA na Fase 3.

## Verificação
- `make test`: unitários + ArchUnit + JaCoCo.
- `make verify`: inclui `OutboxKafkaIT` (Testcontainers): append confirmado chega em `employee_events`; rollback não gera
  evento; mesmo `eventId` consumido duas vezes gera uma linha.
- `make run`: sobe local com H2 e eventos in-process.

# CLAUDE.md — regras do projeto Gente & Gestão

Serviço Java 21 + Spring Boot 4.2. Fonte da verdade: [`docs/prd.md`](docs/prd.md), [`docs/spec.md`](docs/spec.md),
[`docs/adr/`](docs/adr/). Kit de skills: [`docs/skills/README.md`](docs/skills/README.md).

## Fluxo obrigatório
1. **Spec primeiro.** Não escreva código que não esteja no PRD/spec. Pedido fora da spec → proponha a mudança na spec e pare.
2. **Use as skills do kit** (`.claude/skills/`), mesmo sem ser chamado pelo nome:
   feature nova → `spec-to-slices`; regra de negócio → `domain-modeling`; endpoint → `hexagonal-slice`;
   evento → `domain-event`; tabela/JPA → `persistence-migration`; teste → `test-writer`; decisão → `adr-writer`.
3. **Plano aprovado** é versionado em `docs/plans/AAAA-MM-DD-HHMM-<assunto>.md` (nunca sobrescreva um plano).
4. **Commit e push só com aprovação humana explícita**, um commit por assunto (Conventional Commits).
5. Na dúvida sobre escopo, **pergunte**. Não faça além do pedido.

## Arquitetura (ADR 0001) — verificada por ArchUnit
```
domain/          Java puro: aggregates, VOs, eventos, exceções (só java.*)
application/     use cases + ports (sem Spring, Jakarta ou Jackson)
infrastructure/  JPA, outbox, Kafka, config Spring
interfaces/rest/ controllers, DTOs, tratamento de erro
```
- Um pacote por contexto dentro de cada camada: `domain/employee`, `application/employee`, `interfaces/rest/employee`...
- Beans de um contexto ficam na `@Configuration` do próprio contexto (`infrastructure/config/EmployeeConfig`), nunca num arquivo central.
- Transação: o use case recebe o port `TransactionRunner`; nada de `@Transactional` em `application`.
- Evento: o aggregate registra; o use case grava via `DomainEventOutbox` na mesma transação (ADR 0002).
- Erros: lance subclasses de `DomainValidationException` (400), `NotFoundException` (404), `ConflictException` (409)
  ou `InvalidReferenceException` (422). O `ApiExceptionHandler` já converte em Problem Details — não crie outro handler.

## Estilo
- **KISS e YAGNI:** o mínimo para cumprir a spec. Sem interfaces com uma implementação só "para o futuro", sem
  MapStruct, sem Lombok, sem camadas de "service" vazias.
- **Clean Code:** nomes do negócio, métodos curtos, sem comentários óbvios; Javadoc só em tipos e métodos públicos.
- `record` para VOs, commands, results e DTOs. Aggregates sem setters.
- Validação de negócio no domínio; Bean Validation só para formato de entrada HTTP.
- Tempo sempre via `Clock` injetado.

## Testes
- Nome pelo comportamento, em português: `deveRetornar409QuandoEmailJaExiste`.
- Unitário com fakes em memória para ports (sem Mockito em domínio/use case); `@WebMvcTest` para controllers;
  integração com Testcontainers (`*IT`, nunca H2).
- Dados só sintéticos (`@example.com`). Sem `Thread.sleep`.
- `make test` (rápido) e `make verify` (tudo + cobertura ≥ 80% em `domain` + `application`) precisam passar.

## Privacidade (LGPD)
Nome e email nunca em logs, payloads de evento ou mensagens de erro. Nunca leia `.env` nem segredos.

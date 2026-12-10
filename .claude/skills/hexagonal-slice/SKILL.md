---
name: hexagonal-slice
description: Implementa UMA fatia funcional de ponta a ponta na arquitetura hexagonal - port de entrada, use case, ports de saída, adapter e controller REST em /api/v1 com validação, Problem Details e OpenAPI. Use para endpoints F1-F6 depois que o domínio da fatia existir.
---

# hexagonal-slice

## Objetivo
Ligar o domínio ao mundo exterior para uma fatia, respeitando as camadas da spec §2 e os contratos da §5.

## Pré-condições
- Fatia definida por `spec-to-slices`.
- Domínio necessário já existe (senão, usar `domain-modeling` antes).
- Tabelas necessárias já existem (senão, usar `persistence-migration` antes).

## Passos
1. **application**: `XxxCommand`/`XxxQuery` (records), `XxxResult`, interface do use case (port de entrada) e
   implementação. Ports de saída como interfaces em `application.port.out`. Sem anotações Spring.
2. Fluxo de escrita: carregar/criar aggregate → comportamento → `repository.save` →
   `outbox.append(aggregate.pullDomainEvents())`. Transação aberta pela configuração (spec §7), não pelo use case.
3. **infrastructure.config**: registrar o use case como bean e envolver em transação.
4. **interfaces.rest**: controller em `/api/v1/...`; DTOs de request com Bean Validation; DTOs de response separados
   dos results; mapeamento de status exatamente como na spec §5.1; `Location` no 201.
5. Erros: estender o `@RestControllerAdvice` existente com Problem Details (spec §5.3). Mensagem nunca ecoa email/nome.
6. OpenAPI: `@Operation` e respostas documentadas, incluindo o 204 idempotente do DELETE (ADR 0005).
7. Testes: unitário do use case com fakes em memória + `@WebMvcTest` do controller (ver `test-writer`).

## Regras
- Controller não contém regra de negócio; só traduz HTTP ↔ command/result.
- `interfaces` não importa `infrastructure` e vice-versa.
- Paginação: `size` padrão 20, máximo 100, ordenação por `name` (spec §5.2).
- Nada fora da fatia: sem endpoints "de brinde".

## Verificação
- Testes da fatia + `ArchitectureTest` passam.
- Critérios de aceite da fatia cobertos por pelo menos um teste cada.

## Conexões
Usa: `domain-modeling`, `persistence-migration`. Chama: `test-writer`. Eventos da fatia → `domain-event`.

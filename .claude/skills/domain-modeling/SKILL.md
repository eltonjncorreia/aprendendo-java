---
name: domain-modeling
description: Cria ou altera aggregates, value objects, eventos de domínio e exceções de domínio em Java puro, seguindo a seção 3 da spec. Use quando a fatia mexe em regras de negócio ou invariantes. Proíbe Spring, JPA, Jackson e Lombok no pacote domain.
---

# domain-modeling

## Objetivo
Manter o domínio rico e independente de framework (ADR 0001). É onde agentes mais erram: anotações de framework
"vazam" para o domínio e regras viram if's no controller.

## Entradas
- Fatia vinda de `spec-to-slices`
- `docs/spec.md` §3 (VOs, aggregates, invariantes, exceções)

## Passos
1. Localizar na spec cada regra que a fatia toca. Se a regra não existir, pare e peça atualização da spec.
2. Value objects: `record` imutável, validação no construtor canônico, `DomainValidationException(field, message)`.
   Normalizações (ex.: email minúsculo, `trim`) ficam no VO.
3. Aggregates: construtor privado + fábrica estática com intenção (`Employee.hire(...)`); sem setters;
   comportamento com nome do negócio (`deactivate`). Referência a outros aggregates **só por id**.
4. Tempo vem de `java.time.Clock` recebido por parâmetro (nunca `Instant.now()` direto).
5. Eventos de domínio: `record` imutável com `eventId`, `occurredAt` e só identificadores (sem nome/email — LGPD).
   O aggregate acumula eventos e expõe `pullDomainEvents()`.
6. Escrever/atualizar os testes unitários junto (ver `test-writer`): cada invariante tem um teste do caso válido e do inválido.

## Regras rígidas
- Imports permitidos em `..domain..`: `java.*` apenas.
- Proibido: `org.springframework..`, `jakarta..`, `javax.persistence..`, `com.fasterxml..`, `lombok..`.
- Sem lógica de persistência, HTTP ou mensageria.
- Igualdade de aggregate por id; de VO por valor.

## Verificação
- `ArchitectureTest` (ArchUnit) passa — o hook pós-edição roda isso automaticamente.
- Testes unitários do domínio passam e cobrem as invariantes da spec.

## Conexões
Recebe de: `spec-to-slices`. Consumido por: `hexagonal-slice`, `domain-event`, `persistence-migration` (mappers).

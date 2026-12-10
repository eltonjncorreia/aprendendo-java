---
name: persistence-migration
description: Cria migrations Flyway, entidades JPA, repositórios Spring Data e mappers JPA-domínio para os adapters de persistência. Use sempre que uma fatia precisar de tabela, coluna, índice ou novo repositório. Nunca edita migration já commitada.
---

# persistence-migration

## Objetivo
Evoluir o schema de forma versionada e reproduzível (ADR 0003), mantendo o domínio livre de JPA (ADR 0001).

## Passos
1. Conferir o schema alvo na spec §7. Divergiu? Pare e peça atualização da spec.
2. **Migration**: novo arquivo `src/main/resources/db/migration/V<N>__<descricao_snake_case>.sql`, com `N` = maior versão + 1.
   SQL compatível com PostgreSQL **e** H2 em modo PostgreSQL. Constraints de unicidade e FKs no banco (defesa em profundidade).
3. **Verificar imutabilidade**: rode `git log --oneline -- src/main/resources/db/migration/` — qualquer `V*.sql` já commitado
   **não pode ser alterado**. Correção = nova migration.
4. **Entidade JPA** em `infrastructure.persistence.entity` (`XxxJpaEntity`), com `@Version` onde houver concorrência.
5. **Repositório** Spring Data em `infrastructure.persistence` + adapter que implementa o port de saída de `application`.
6. **Mapper** explícito entidade ↔ aggregate (sem MapStruct por padrão; mapeamento manual é mais fácil de revisar).
7. Teste de integração do adapter com PostgreSQL via Testcontainers (ver `test-writer`).

## Regras
- `spring.jpa.hibernate.ddl-auto=validate` — o Hibernate nunca cria schema.
- Domínio nunca recebe `@Entity`; port de saída nunca expõe entidade JPA.
- Consultas de listagem sempre paginadas.
- Dados de seed, se houver, só sintéticos (`@example.com`).

## Conexões
Usado por: `hexagonal-slice`, `domain-event`. Testado por: `test-writer`.

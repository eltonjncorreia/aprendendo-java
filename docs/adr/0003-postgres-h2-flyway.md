# ADR 0003 — PostgreSQL em produção, H2 local e migrations com Flyway

- **Status:** aceito
- **Data:** 2026-12-10

## Contexto
O enunciado pede JPA, PostgreSQL em produção ou H2 para testes/execução local, migrations Flyway ou Liquibase em
`resources/db/migration`, e que a aplicação rode com ou sem container.

## Decisão
- **PostgreSQL 16** no perfil `prod` e no `docker-compose.yml`.
- **H2 em memória, modo PostgreSQL** no perfil `local` (padrão), para `mvn spring-boot:run` sem Docker.
- **Flyway** com migrations SQL versionadas em `src/main/resources/db/migration`; `ddl-auto=validate` (o Hibernate nunca altera o schema).
- Testes de integração rodam contra **PostgreSQL real via Testcontainers**, não contra H2.
- Migration já aplicada nunca é editada; correções entram como nova versão.

## Alternativas consideradas
| Alternativa | Por que não |
|---|---|
| Liquibase | Equivalente; Flyway com SQL puro é mais legível na revisão e mais simples para o agente gerar corretamente. |
| `ddl-auto=update` | Schema não versionado e não reproduzível. |
| Só H2 em todo lugar | Esconde diferenças reais (índices funcionais, `SKIP LOCKED`, tipos). |
| Só PostgreSQL | Obrigaria Docker para rodar localmente, contrariando o enunciado. |

## Consequências
- Positivas: execução local sem dependências; integração fiel à produção; schema auditável.
- Negativas: o SQL precisa ser compatível com os dois bancos (ex.: `SKIP LOCKED` só no Postgres — o relay usa fallback no H2).
- Risco: algo funcionar no H2 e falhar no Postgres — mitigado pelos testes com Testcontainers no CI.

# AI_USAGE — Diário de engenharia com agentes de IA

> Documento vivo, atualizado a cada fase. As seções 3 a 10 ainda estão em andamento.
> Sessões sanitizadas (sem dados sensíveis) ficam em `docs/ai-sessions/` a partir da Fase 1.

## 1. Setup

| Item | Valor |
|---|---|
| Agente | Claude Code (CLI), modelo Claude Opus 5.5 |
| Ambiente | Linux (WSL2) |
| Modo de trabalho | *Plan mode* para planejar; execução fase a fase, com aprovação humana antes de cada commit |
| Ferramentas planejadas | Skills do projeto em `.claude/skills/`, hooks e permissões em `.claude/settings.json` (Fase 1) |

## 2. Divisão do trabalho

| Papel | Humano | Agente |
|---|---|---|
| Ler e interpretar o enunciado | Revisa | Resume e levanta requisitos |
| Plano de fases | Decide o escopo de cada fase e aprova | Propõe |
| Escolha do kit de skills | Decide | Propõe e justifica (inclui rejeitadas) |
| PRD, spec e ADRs | Revisa, corrige e aprova | Escreve o rascunho a partir do enunciado |
| Código de produção | Revisa cada PR; precisa saber explicar sem o agente | Gera por fatia, seguindo a spec e as skills |
| Commits | **Aprova cada commit antes** | Prepara o diff e a mensagem |

Regra geral: o agente não gera código que não possa ser rastreado até uma seção da [spec](docs/spec.md).

## 3. Tabela de decisões

| # | Decisão | Quem propôs | Quem decidiu | Registro |
|---|---|---|---|---|
| 1 | Plano em fases: spec → kit de skills → código | Agente | Humano | — |
| 2 | Kit com 7 skills (sem a `pre-pr-review` opcional) | Agente | Humano | Fase 1 |
| 3 | Executar só a Fase 0 nesta etapa | Humano | Humano | — |
| 4 | Arquitetura hexagonal com domínio sem framework | Agente | Humano (revisão) | [ADR 0001](docs/adr/0001-arquitetura-hexagonal.md) |
| 5 | Kafka + Transactional Outbox | Agente | Humano (revisão) | [ADR 0002](docs/adr/0002-kafka-com-outbox.md) |
| 6 | PostgreSQL + H2 + Flyway | Agente | Humano (revisão) | [ADR 0003](docs/adr/0003-postgres-h2-flyway.md) |
| 7 | Versionamento `/api/v1` | Agente | Humano (revisão) | [ADR 0004](docs/adr/0004-versionamento-api.md) |
| 8 | `DELETE` = desativação lógica | Agente | Humano (revisão) | [ADR 0005](docs/adr/0005-delete-como-desativacao.md) |
| 9 | Outbox no próprio PostgreSQL, sem MongoDB | Humano perguntou; agente propôs | Humano | [ADR 0002](docs/adr/0002-kafka-com-outbox.md), [plano](docs/plans/2026-12-10-1947-fase2-esqueleto-e-outbox.md) |
| 10 | Antecipar o Outbox para logo após o esqueleto | Humano | Humano | [plano](docs/plans/2026-12-10-1947-fase2-esqueleto-e-outbox.md) |
| 11 | Spring Boot 4.2 em vez de 3.x | Agente | Agente (registrado para revisão) | spec §1 |
| 12 | Relay para no primeiro erro (preserva ordem) | Agente | Agente (registrado para revisão) | spec §7 |
| 13 | Swagger antecipado da Fase 4 (springdoc 3.2.1) | Agente sugeriu | Humano | `OpenApiConfig` |
| 14 | Health só em `GET /health`, sem subrotas | Humano | Humano (agente perguntou o significado) | spec §9 |

## 4. Intervenções humanas

| # | Momento | O que o agente ia fazer | Intervenção | Efeito |
|---|---|---|---|---|
| 1 | Após a leitura do enunciado | Partir para o planejamento | Pedido explícito: "só a leitura" | O agente parou; o plano só veio quando pedido. |
| 2 | Aprovação do plano | Seguir para a implementação com 5 skills genéricas | Pediu antes a opinião sobre quais skills o sistema precisa | Kit refeito: 7 skills, com rejeitadas, permissões e salvaguardas. |
| 3 | Início da execução | Criar projeto e `CLAUDE.md` | Limitou a execução à Fase 0 | Nenhum código nem `CLAUDE.md` criado nesta etapa. |
| 4 | Antes do commit | Commitar ao fim da fase | Exigiu revisão e aprovação de cada commit | Commit só após aprovação explícita. |
| 5 | Revisão da Fase 0 | Deixar o plano de implementação fora do repositório (só no arquivo local do plan mode) | Exigiu planos versionados no repo, por data e hora | Criada `docs/plans/` com nome `AAAA-MM-DD-HHMM-<assunto>.md`. |

## 5. Evolução das skills
Kit documentado em [`docs/skills/README.md`](docs/skills/README.md); casos de avaliação em [`docs/skills/evals/`](docs/skills/evals/README.md).

| Versão | Data | Mudança | O que deu errado antes |
|---|---|---|---|
| proposta 0 | 2026-12-10 | 5 skills genéricas no primeiro plano | Sem `spec-to-slices` (nada impedia código sem spec), sem `persistence-migration`, sem rejeitadas/permissões/salvaguardas. Refeito após pedido humano. |
| v1 | 2026-12-10 | 7 skills + hooks `block-secrets`, `protect-migrations`, `post-edit-check` + permissões | Primeira regra de permissão negava `Edit` em `db/migration/**` e impediria criar migrations; `deny` em `.env.*` bloquearia `.env.example`. Ambos trocados por hooks. |

Os evals E01–E10 ainda não foram executados: dependem do código das Fases 2+.

**Lacuna observada na v1 (para a v2):** o passo 7 da `domain-event` pede teste do aggregate e do fluxo HTTP, mas na
fatia do Outbox ainda não existiam aggregate nem endpoint. O agente adaptou (append direto no outbox nos testes) e
registrou aqui. Na v2 a skill deve separar "infraestrutura de eventos" de "evento de um caso de uso".

## 6. Prompts que funcionaram e um que falhou
*A preencher.*

## 7. Verificação
| Etapa | Verificação | Resultado |
|---|---|---|
| Fase 2 + Outbox | `make test`: 26 testes (unit, ArchUnit, fluxo local com H2) | verde; cobertura de linhas 100% em `domain` e `application` |
| Fase 2 + Outbox | `make verify`: `OutboxKafkaIT` com PostgreSQL + Kafka (Testcontainers) | 3/3 verdes: entrega, rollback sem evento, idempotência |
| Fase 2 + Outbox | `make run` + `GET /actuator/health` | `UP`; métrica `outbox.pending` exposta |

Previsto ainda: CI (Fase 5) e revisão humana de cada PR.

## 8. O que não foi delegado
- Decidir o escopo de cada fase.
- Aprovar commits.
- *(a completar)*

## 9. Números
| Métrica | Valor |
|---|---|
| Tempo total | *a medir* |
| % do código gerado por agentes | *a medir* |
| Custo | *a medir* |

## 10. O que faria diferente
*A preencher ao final.*

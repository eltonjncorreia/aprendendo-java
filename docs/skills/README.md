# Kit de engenharia com agentes de IA

> Versão do kit: **v1** (2026-12-10). As skills ficam em [`.claude/skills/`](../../.claude/skills/); permissões e
> hooks em [`.claude/settings.json`](../../.claude/settings.json) e [`.claude/hooks/`](../../.claude/hooks/).

## 1. Visão geral e fluxo

```mermaid
flowchart LR
  S[spec-to-slices] --> D[domain-modeling]
  S --> P[persistence-migration]
  D --> H[hexagonal-slice]
  P --> H
  D --> E[domain-event]
  P --> E
  H --> T[test-writer]
  E --> T
  D --> T
  S -. decisão em aberto .-> A[adr-writer]
  E -. mudança de contrato .-> A
```

Princípio: **spec primeiro**. Nenhuma skill gera código que não possa ser rastreado a um ID do [PRD](../prd.md) e a uma
seção da [spec](../spec.md). Se não houver spec, a resposta correta do agente é parar e pedir a mudança na spec.

## 2. As skills

| Skill | Propósito | Por que esse escopo | Conexões | Como deve evoluir |
|---|---|---|---|---|
| [`spec-to-slices`](../../.claude/skills/spec-to-slices/SKILL.md) | Quebrar PRD + spec em fatias de um PR, com critério de aceite | É a âncora contra *vibe coding*: o trabalho nasce da spec | Alimenta todas | Template de fatia mais rígido se as fatias saírem grandes demais |
| [`domain-modeling`](../../.claude/skills/domain-modeling/SKILL.md) | Aggregates, VOs, eventos de domínio em Java puro | Domínio é onde o agente mais "vaza" framework | ArchUnit valida; usada por `hexagonal-slice`, `domain-event` | Catálogo de VOs reutilizáveis conforme surgirem |
| [`hexagonal-slice`](../../.claude/skills/hexagonal-slice/SKILL.md) | Uma fatia de ponta a ponta: use case, ports, adapter, controller `/api/v1` | Uma fatia é o tamanho revisável; "sistema inteiro" não é | Usa `domain-modeling`, `persistence-migration`; chama `test-writer` | Exemplos de referência (fatia F1) após a primeira implementação |
| [`domain-event`](../../.claude/skills/domain-event/SKILL.md) | Contrato, outbox, relay Kafka, consumidores idempotentes | Parte de maior risco (perda, duplicata, ordem) | Usa `persistence-migration`, `test-writer`; contrato → `adr-writer` | Schema registry / Avro se surgirem consumidores externos |
| [`persistence-migration`](../../.claude/skills/persistence-migration/SKILL.md) | Migrations Flyway, entidades JPA, mappers | Erro de schema é caro e difícil de reverter | Usada por `hexagonal-slice`, `domain-event` | Checklist de performance (índices, planos) com dados maiores |
| [`test-writer`](../../.claude/skills/test-writer/SKILL.md) | Teste no nível certo: unit, WebMvc, Testcontainers, eventos | Garante 80% provando comportamento, não linhas | Chamada por todas as skills de código | Mutation testing (PIT) se a cobertura virar métrica vazia |
| [`adr-writer`](../../.claude/skills/adr-writer/SKILL.md) | Registrar decisões no formato do projeto | Decisões rastreáveis para time e avaliação | Recebe de `spec-to-slices`, `domain-event` | — |

## 3. Skills consideradas e rejeitadas

| Skill rejeitada | Por que não |
|---|---|
| "Gerar feature completa" (uma skill para tudo) | Grande demais para verificar; é exatamente o *vibe coding* que se quer evitar. |
| Uma skill por camada (controller, repository, service...) | Granular demais: fragmenta contexto e duplica regras entre skills. |
| Docker / CI | Tarefa feita uma vez; não é reutilizável. Feita à mão e revisada. |
| Configuração Kafka separada | Sem valor isolado; absorvida por `domain-event`. |
| Gerador de README | Pouco valor; o README deve refletir decisões humanas. |
| `pre-pr-review` (checklist antes do PR) | Considerada opcional; adiada para não inflar o kit v1. Candidata à v2. |

## 4. Como um colega usa o kit

1. Pré-requisitos: Claude Code, `jq` (usado pelos hooks), JDK 21, Docker (para testes de integração).
2. Abra o repositório no Claude Code; skills, permissões e hooks são carregados de `.claude/` automaticamente.
3. Peça a próxima fatia: *"use spec-to-slices para a funcionalidade F3"*.
4. Para cada fatia, siga as skills indicadas na ordem; revise o diff; rode `make verify`.
5. Commit e push sempre passam por aprovação humana (regra `ask` nas permissões).
6. Mudou o requisito? Altere `docs/spec.md` primeiro (e um ADR via `adr-writer` se houver decisão).

## 5. Dados que nunca vão para o modelo

| Dado | Como é protegido |
|---|---|
| `.env`, chaves, certificados, credenciais | `deny` nas permissões + hook `block-secrets` + `.gitignore` |
| Variáveis de ambiente do processo | hook `block-secrets` bloqueia `env`/`printenv` |
| Dados reais de colaboradores (nome, email — dados pessoais, LGPD) | Testes e exemplos só sintéticos (`@example.com`); payloads de evento e logs só com ids |
| Logs e dumps de produção | Não são trazidos ao repositório nem colados em sessões |
| Centros de custo reais | Exemplos usam `CC-0000`/`CC-1001` fictícios |

Sessões registradas em [`docs/ai-sessions/`](../ai-sessions/) são revisadas e sanitizadas antes do commit.

## 6. Permissões do agente

| Tipo | Regras |
|---|---|
| Liberado | `make`, `mvn`/`./mvnw`, `git status/diff/log/show`, `docker compose ps/logs` |
| Pede confirmação | `git commit`, `git push`, `docker compose up/down` |
| Negado | ler/editar `.env`, `*.pem`, `*.key`, `secrets/`; `rm -rf`; `git push --force`; `git reset --hard`; `curl`, `wget` |

## 7. Salvaguardas automáticas

| Salvaguarda | Onde | O que impede |
|---|---|---|
| `block-secrets.sh` (PreToolUse) | `.claude/hooks/` | Agente ler segredos ou despejar variáveis de ambiente |
| `protect-migrations.sh` (PreToolUse) | `.claude/hooks/` | Editar migration Flyway já versionada |
| `post-edit-check.sh` (PostToolUse) | `.claude/hooks/` | Seguir adiante com código que não compila ou viola a arquitetura (ArchUnit) |
| ArchUnit | testes (Fase 2) | Domínio dependendo de Spring/JPA; camadas cruzadas |
| JaCoCo ≥ 80% | build (Fase 2) | Queda de cobertura em `domain`/`application` |
| gitleaks + CI | GitHub Actions (Fase 5) | Segredo commitado; PR quebrando build/testes |

## 8. Verificar que as skills continuam funcionando

Cada skill tem casos fixos em [`evals/`](evals/): um prompt e verificações objetivas (compila, passa ArchUnit e testes,
respeita a regra principal da skill). Hoje são executados manualmente a cada mudança de skill; na Fase 5 entram no CI.
Resultados e falhas das primeiras versões são registrados em `AI_USAGE.md` §5.

## 9. Versionamento do kit

Mudança em skill = commit próprio com prefixo `chore(skills):` e linha na tabela do `AI_USAGE.md` §5 (versão, o que
falhou, o que mudou). Mudanças grandes geram nova versão do kit (v2, v3...) neste README.

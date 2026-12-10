> Plano de implementação versionado em 2026-12-10 12:13 (-03). Status: aprovado; Fase 0 executada.

# Plano — Teste Sênior Dezembro 2026 (Gente & Gestão, Java/Spring Boot)

## Contexto
Desafio técnico (gist `soamazyng/077201ba...`): serviço de Employees/Departments/Positions com DDD + Hexagonal,
eventos assíncronos, testes ≥80%, Docker, e — com o mesmo peso — um **kit de skills de IA** documentado
(`docs/`, `AI_USAGE.md`, `docs/ai-sessions/`). "Vibe coding" é penalizado: o processo spec-driven precisa ficar
visível no histórico de commits/PRs.

## Escolhas padrão (ajustáveis)
Java 21 · Spring Boot 3.x · Maven · Kafka (preferido no teste) · PostgreSQL (prod/compose) + H2 (local rápido) ·
Flyway · Testcontainers · springdoc-openapi · GitHub Actions · Outbox pattern.

## Fase 0 — Spec antes do código (1º PR)
- `docs/prd.md`: problema, personas (RH), escopo/fora de escopo, critérios de aceite por endpoint.
- `docs/spec.md`: modelo de domínio, invariantes (email único, status ACTIVE/INACTIVE, level enum),
  contratos REST (request/response/erros), contratos dos eventos (schema, versão, chave Kafka), tabela `employee_events`.
- `docs/adr/`: 0001 hexagonal, 0002 Kafka + Outbox, 0003 Postgres/H2 + Flyway, 0004 versionamento `/api/v1`,
  0005 DELETE = desativação lógica (gera `EmployeeStatusChangedEvent`).
- Iniciar `AI_USAGE.md` (setup, divisão de trabalho) desde o primeiro dia.

## Fase 1 — Kit de skills de IA (2º PR, antes do código de produção)
Em `.claude/skills/` + `docs/skills/README.md` (propósito, escopo, conexões, evolução de cada uma):
1. `spec-to-slices` — lê prd/spec e quebra em fatias com critério de aceite; sem spec, não gera código. Alimenta todas.
2. `domain-modeling` — aggregates, VOs e invariantes (`Email`, `EmployeeStatus`, `Employee.deactivate()`) sem Spring/JPA. Validada por ArchUnit.
3. `hexagonal-slice` — uma feature por vez: use case → ports → adapter → controller `/api/v1` (validação, Problem Details, OpenAPI). Usa 2 e 5, chama 6.
4. `domain-event` — contrato do evento + outbox + producer/consumer Kafka + idempotência por `eventId` + `employee_events`. Usa 5 e 6.
5. `persistence-migration` — migration Flyway + entidade JPA + mapper JPA↔domínio; nunca editar migration já aplicada.
6. `test-writer` — unit (domínio), integração com Testcontainers, publicar/consumir eventos; mira ≥80%.
7. `adr-writer` — registra decisões em `docs/adr/` em formato fixo.
- **Rejeitadas (documentar o porquê):** "feature completa" numa skill só (grande demais, vibe coding); uma skill por camada
  (fragmenta contexto); Docker/CI (tarefa única); config Kafka separada (absorvida pela `domain-event`); gerador de README.
- **Uso por um colega:** fluxo `spec-to-slices` → `domain-modeling` → `hexagonal-slice`/`domain-event` → `test-writer` → `adr-writer`, descrito no README do kit.
- **Dados que nunca vão ao modelo:** `.env`/credenciais, dados reais de colaboradores (dados pessoais, LGPD), logs de produção,
  centros de custo reais. Testes usam só dados sintéticos.
- **Permissões do agente** (`.claude/settings.json`): liberar `mvn`, `git` leitura, `docker compose`; bloquear leitura de `.env`,
  `git push`, `rm -rf` e rede externa.
- **Salvaguardas automáticas:** hook PreToolUse bloqueando segredos; hook PostToolUse compilando + ArchUnit após edições;
  ArchUnit (domínio sem Spring/JPA); JaCoCo com gate de 80%; gitleaks; CI.
- **Verificação contínua das skills:** prompts de teste fixos por skill; a saída precisa compilar e passar ArchUnit + testes; roda no CI.

## Fase 2 — Esqueleto do projeto
- Pacotes: `domain`, `application`, `infrastructure`, `interfaces`.
- `pom.xml`, profiles `local` (H2) e `prod` (Postgres), Flyway em `resources/db/migration`
  (V1 departments/positions/employees, V2 employee_events, V3 outbox).
- Testes ArchUnit desde já.

## Fase 3 — Domínio e aplicação (um PR por fatia)
- Domínio puro: `Employee` (aggregate, `deactivate()` registra evento de domínio), `Department`, `Position`,
  VOs `Email`, `EmployeeId`, `CostCenterCode`, `Level`, `EmployeeStatus`.
- Use cases: CreateDepartment, CreatePosition, CreateEmployee, ListEmployees, SearchByDepartment, DeactivateEmployee.
- Ports de saída: repositórios, `DomainEventPublisher`.
- Unit tests com alta cobertura.

## Fase 4 — Infraestrutura e interfaces
- Adapters JPA (entidades separadas do domínio + mappers).
- REST `/api/v1/...` com os 6 endpoints, Bean Validation, `@ControllerAdvice` (Problem Details), Swagger.
- Eventos: Outbox na mesma transação → relay agendado publica no Kafka → consumers gravam log estruturado
  e `employee_events` (idempotência por eventId). Interface de mensageria desacoplada (trocar Kafka por Spring Events no profile local).
- Testes de integração: Testcontainers (Postgres + Kafka), fluxo publicar/consumir.

## Fase 5 — Operação e entrega
- `Dockerfile` multi-stage; `docker-compose.yml` (app + Postgres + Kafka); roda também sem container (H2 + eventos in-process).
- Actuator, logs JSON, GitHub Actions (build, testes, cobertura, ArchUnit).
- Diagrama de arquitetura (Mermaid no README).
- Verificação contínua das skills: prompts de teste/evals simples que checam se a saída de cada skill passa ArchUnit + testes.
- `README.md` completo (arquitetura, build/test/run, Docker, exemplos curl, Swagger, eventos, DB padrão, link do kit e `AI_USAGE.md`).

## Fase 6 — Documentação do uso de IA (contínua, fechada no fim)
- `docs/ai-sessions/`: trechos sanitizados de sessões, incluindo falhas das primeiras versões das skills.
- `AI_USAGE.md` com as 10 seções: setup, divisão, tabela de decisões, ≥5 intervenções, evolução das skills,
  prompts bons + 1 que falhou, verificação, o que não foi delegado, números (tempo, % código por agente, custo), o que faria diferente.

## Verificação
- `mvn verify` verde (unit + integração + ArchUnit + JaCoCo ≥80%).
- `docker compose up` → criar department/position/employee via curl, desativar, conferir `employee_events` e logs.
- Rodar sem Docker com profile `local` (H2).
- CI verde no repositório público; histórico mostra spec → skills → código em PRs separados.

# Spec técnica — Serviço de Gente & Gestão

> Status: rascunho v1 · Data: 2026-12-10 · Implementa o [PRD](prd.md). Decisões em [`adr/`](adr/).
> Esta spec é a fonte para o agente: código que não puder ser rastreado até uma seção daqui não deve ser gerado.

## 1. Stack

Java 21 · Spring Boot 4.2 · Maven (Wrapper) · Spring Data JPA · Flyway · PostgreSQL 16 (prod/compose) · H2 (local/testes rápidos) ·
Apache Kafka · springdoc-openapi · JUnit 5 · AssertJ · Testcontainers · ArchUnit · JaCoCo.

## 2. Arquitetura

Hexagonal, em quatro camadas ([ADR 0001](adr/0001-arquitetura-hexagonal.md)). Pacote base: `br.com.gentegestao`.

```
interfaces/      → adapters de entrada HTTP: REST controllers, DTOs, tratamento de erro
application/     → use cases, ports de entrada e de saída, comandos/resultados
domain/          → aggregates, value objects, eventos de domínio, exceções de domínio (Java puro)
infrastructure/  → adapters de saída e de mensageria: JPA, outbox, Kafka (publicação e consumo), configuração Spring
```

**Regras de dependência** (verificadas por ArchUnit):

- `domain` depende só de `java..` e de si mesmo.
- `application` depende só de `domain` e SLF4J: sem Spring, Jakarta, Jackson ou adapters (beans e transações são montados em `infrastructure.config`).
- `interfaces` e `infrastructure` dependem de `application`/`domain`, nunca uma da outra.

## 3. Modelo de domínio

### 3.1 Value objects

| VO | Regra |
|---|---|
| `EmployeeId`, `DepartmentId`, `PositionId` | UUID, não nulo. Gerado no domínio (`EmployeeId.newId()`). |
| `PersonName` | 2–150 caracteres após `trim`; não vazio. |
| `Email` | Formato válido (RFC simplificada), até 254 caracteres; normalizado para minúsculas. Igualdade pelo valor normalizado. |
| `DepartmentName` | 2–100 caracteres após `trim`. Igualdade ignora maiúsculas/minúsculas. |
| `CostCenterCode` | Padrão `^CC-\d{4,6}$` (ex.: `CC-1001`). *Premissa*: o enunciado não define o formato. |
| `PositionTitle` | 2–100 caracteres após `trim`. |
| `Level` | Enum `JUNIOR`, `PLENO`, `SENIOR`. |
| `EmployeeStatus` | Enum `ACTIVE`, `INACTIVE`. |

VOs validam no construtor e lançam `DomainValidationException(field, message)`.

### 3.2 Aggregates

**`Department`** — `id`, `name: DepartmentName`, `costCenterCode: CostCenterCode`.

**`Position`** — `id`, `title: PositionTitle`, `level: Level`.

**`Employee`** (aggregate root com eventos)

| Campo | Tipo |
|---|---|
| `id` | `EmployeeId` |
| `name` | `PersonName` |
| `email` | `Email` |
| `departmentId` | `DepartmentId` (referência por id, não por objeto) |
| `positionId` | `PositionId` |
| `createdAt` | `Instant` (vem de um `Clock` injetado — testável) |
| `status` | `EmployeeStatus` |

Comportamento:

- `Employee.hire(name, email, departmentId, positionId, clock)` → cria com `ACTIVE` e registra `EmployeeCreatedEvent`.
- `employee.deactivate(clock)` → se `ACTIVE`, muda para `INACTIVE` e registra `EmployeeStatusChangedEvent`; se já `INACTIVE`, não faz nada.
- `pullDomainEvents()` → devolve e limpa a lista de eventos pendentes.
- Não há setters públicos.

### 3.3 Invariantes que dependem de outros aggregates (domain service / use case)

| Invariante | Onde é garantida |
|---|---|
| Email único entre todos os colaboradores | `CreateEmployeeUseCase` consulta o port + constraint `UNIQUE` no banco (defesa em profundidade). |
| Departamento e cargo existem | `CreateEmployeeUseCase` consulta os ports antes de `hire`. |
| Nome de departamento único (case-insensitive) | Use case + índice único em `lower(name)`. |
| Título + nível de cargo únicos | Use case + constraint `UNIQUE(lower(title), level)`. |

### 3.4 Exceções de domínio → HTTP

| Exceção | HTTP |
|---|---|
| `DomainValidationException` | 400 |
| `EmployeeNotFoundException` | 404 |
| `DuplicateEmailException`, `DuplicateDepartmentException`, `DuplicatePositionException` | 409 |
| `DepartmentNotFoundException`, `PositionNotFoundException` (referência inválida no cadastro) | 422 |

## 4. Casos de uso (application)

| Use case | Entrada | Saída | PRD |
|---|---|---|---|
| `CreateDepartmentUseCase` | `CreateDepartmentCommand(name, costCenterCode)` | `DepartmentResult` | F1 |
| `CreatePositionUseCase` | `CreatePositionCommand(title, level)` | `PositionResult` | F2 |
| `CreateEmployeeUseCase` | `CreateEmployeeCommand(name, email, departmentId, positionId)` | `EmployeeResult` | F3, F7 |
| `ListEmployeesUseCase` | `ListEmployeesQuery(status?, page, size)` | `PageResult<EmployeeResult>` | F4 |
| `SearchEmployeesByDepartmentUseCase` | `departmentName, page, size` | `PageResult<EmployeeResult>` | F5 |
| `DeactivateEmployeeUseCase` | `EmployeeId` | `void` | F6, F8 |

**Ports de saída:** `EmployeeRepository`, `DepartmentRepository`, `PositionRepository`, `DomainEventOutbox`
(grava eventos pendentes na mesma transação), `ClockProvider` (ou `java.time.Clock`).

Fluxo de escrita (cadastro e desativação): carregar/criar aggregate → executar comportamento → `repository.save` →
`outbox.append(aggregate.pullDomainEvents())` → commit. Tudo numa transação.

## 5. API REST

Base: `/api/v1` · JSON · OpenAPI em `/swagger-ui.html` e `/v3/api-docs`.

### 5.1 Endpoints

| Método | Path | Sucesso | Erros |
|---|---|---|---|
| `POST` | `/departments` | 201 + `Location` | 400, 409 |
| `POST` | `/positions` | 201 + `Location` | 400, 409 |
| `POST` | `/employees` | 201 + `Location` | 400, 409, 422 |
| `GET` | `/employees?status=&page=&size=` | 200 | 400 |
| `GET` | `/employees/search?department=&page=&size=` | 200 | 400 |
| `DELETE` | `/employees/{id}` | 204 | 400 (id inválido), 404 |

### 5.2 Contratos

`POST /departments`
```json
// request
{ "name": "RH", "costCenterCode": "CC-1001" }
// 201
{ "id": "6f1c...", "name": "RH", "costCenterCode": "CC-1001" }
```

`POST /positions`
```json
// request
{ "title": "Analista de Dados", "level": "PLENO" }
// 201
{ "id": "a2b4...", "title": "Analista de Dados", "level": "PLENO" }
```

`POST /employees`
```json
// request
{ "name": "Maria Exemplo", "email": "maria.exemplo@example.com",
  "departmentId": "6f1c...", "positionId": "a2b4..." }
// 201
{ "id": "c9d0...", "name": "Maria Exemplo", "email": "maria.exemplo@example.com",
  "departmentId": "6f1c...", "positionId": "a2b4...",
  "createdAt": "2026-12-10T13:00:00Z", "status": "ACTIVE" }
```

`GET /employees` e `GET /employees/search`
```json
{ "content": [ { "...": "EmployeeResponse" } ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }
```
Ordenação fixa por `name` asc. `size` padrão 20, máximo 100 (acima disso → 400).

### 5.3 Erros — Problem Details (RFC 9457)

```json
{ "type": "https://gentegestao.example/errors/duplicate-email",
  "title": "Email já cadastrado",
  "status": 409,
  "detail": "Já existe um colaborador com este email.",
  "instance": "/api/v1/employees",
  "errors": [ { "field": "email", "message": "já cadastrado" } ] }
```
`errors` aparece só em 400. Mensagens de erro não ecoam o email enviado.

## 6. Eventos

### 6.1 Transporte

- Tópico Kafka: `gente-gestao.employee-events.v1` · chave: `employeeId` (garante ordem por colaborador).
- Publicação via **outbox** + relay ([ADR 0002](adr/0002-kafka-com-outbox.md)).
- Port de saída `EventPublisher` com dois adapters: `KafkaEventPublisher` (perfil `prod`/compose) e
  `SpringEventPublisher` com `@Async` (perfil `local`, sem Kafka).

### 6.2 Envelope (JSON)

```json
{ "eventId": "uuid",
  "eventType": "EmployeeCreatedEvent",
  "eventVersion": 1,
  "occurredAt": "2026-12-10T13:00:00Z",
  "aggregateId": "employeeId",
  "payload": { } }
```

### 6.3 Payloads (sem nome nem email — LGPD)

`EmployeeCreatedEvent` v1
```json
{ "employeeId": "uuid", "departmentId": "uuid", "positionId": "uuid", "status": "ACTIVE" }
```

`EmployeeStatusChangedEvent` v1
```json
{ "employeeId": "uuid", "previousStatus": "ACTIVE", "newStatus": "INACTIVE" }
```

Evolução: campos novos só como opcionais na mesma versão; mudança incompatível → `eventVersion` 2 e novo tópico `.v2`.

### 6.4 Consumidores internos

| Consumer | Ação |
|---|---|
| `EmployeeEventAuditConsumer` | Grava em `employee_events`. Idempotente: `INSERT ... ON CONFLICT (event_id) DO NOTHING` (ou checagem prévia no H2). |
| `EmployeeEventLogConsumer` | Log estruturado JSON: `eventId`, `eventType`, `employeeId`, `occurredAt`. |

Falha no consumo: 3 tentativas com backoff; depois, dead-letter topic `gente-gestao.employee-events.v1.DLT`.

## 7. Persistência

Flyway em `src/main/resources/db/migration`. SQL compatível com PostgreSQL e H2 (modo PostgreSQL).

| Migration | Conteúdo |
|---|---|
| `V1__create_departments_positions_employees.sql` | tabelas de cadastro |
| `V2__create_employee_events.sql` | histórico consumido |
| `V3__create_outbox_events.sql` | outbox |

```sql
departments (id UUID PK, name VARCHAR(100) NOT NULL, name_key VARCHAR(100) NOT NULL UNIQUE,
             cost_center_code VARCHAR(9) NOT NULL)
  -- name_key = nome normalizado (trim + minúsculas): o H2 não tem índice funcional em lower(name)
positions   (id UUID PK, title VARCHAR(100) NOT NULL, title_key VARCHAR(100) NOT NULL, level VARCHAR(10) NOT NULL)
  -- UNIQUE (title_key, level)
employees   (id UUID PK, name VARCHAR(150) NOT NULL, email VARCHAR(254) NOT NULL UNIQUE,
             department_id UUID NOT NULL FK, position_id UUID NOT NULL FK,
             created_at TIMESTAMP WITH TIME ZONE NOT NULL, status VARCHAR(10) NOT NULL,
             version BIGINT NOT NULL)              -- lock otimista
  -- índices: department_id, status, name
employee_events (id BIGINT IDENTITY PK, event_id UUID NOT NULL UNIQUE, event_type VARCHAR(60) NOT NULL,
                 event_version INT NOT NULL,
                 employee_id UUID NOT NULL, occurred_at TIMESTAMPTZ NOT NULL,
                 payload TEXT NOT NULL, consumed_at TIMESTAMPTZ NOT NULL)
outbox_events   (id UUID PK, seq BIGINT IDENTITY UNIQUE, aggregate_id UUID NOT NULL, event_type VARCHAR(60) NOT NULL,
                 event_version INT NOT NULL, payload TEXT NOT NULL, occurred_at TIMESTAMPTZ NOT NULL,
                 published_at TIMESTAMPTZ NULL, attempts INT NOT NULL DEFAULT 0)
  -- índice (published_at, seq); seq dá a ordem exata de gravação (eventos da mesma transação têm o mesmo occurred_at)
```

Tabelas de infraestrutura (`outbox_events`, `employee_events`) são acessadas com `JdbcClient`. Entidades JPA ficam em `infrastructure.persistence` e são convertidas para o domínio por mappers. O domínio nunca vê `@Entity`.
Transações são abertas nos adapters de entrada/configuração (beans dos use cases decorados), mantendo `application` sem Spring.

**Relay do outbox:** `RelayOutboxService` (application), agendado em `infrastructure` a cada 1 s numa transação.
Lê até 100 eventos pendentes em ordem de `seq` (`FOR UPDATE SKIP LOCKED` no Postgres, via `app.outbox.skip-locked`),
publica, espera a confirmação e marca `published_at`. Na primeira falha incrementa `attempts` e encerra a rodada,
para não inverter a ordem. O adapter do outbox exige transação aberta (`Propagation.MANDATORY`).

## 8. Perfis e execução

| Perfil | Banco | Mensageria | Uso |
|---|---|---|---|
| `local` (padrão) | H2 em memória | Spring Events `@Async` | `mvn spring-boot:run`, sem Docker |
| `prod` | PostgreSQL | Kafka | `docker compose up` |
| testes de integração | PostgreSQL + Kafka via Testcontainers | Kafka | `mvn verify` |

Config via variáveis de ambiente (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`); nada sensível versionado.

## 9. Observabilidade

- Actuator: `/actuator/health` (com checagem de DB e Kafka no `prod`), `/actuator/info`, `/actuator/metrics`.
- Logs JSON (Logback + encoder estruturado) com `traceId`; sem nome/email.
- Métrica `outbox.pending` (gauge) para alertar fila parada.

## 10. Estratégia de testes

| Nível | O quê | Ferramenta |
|---|---|---|
| Unitário | VOs, aggregates, use cases (ports com fakes em memória) | JUnit 5, AssertJ |
| Arquitetura | Regras de dependência do §2 | ArchUnit |
| Web | Controllers, validação, mapeamento de erros | `@WebMvcTest` |
| Integração | Repositórios, migrations, fluxo HTTP → banco → outbox → Kafka → `employee_events` | Testcontainers |
| Idempotência | Mesmo `eventId` consumido 2× gera 1 linha | Testcontainers |

Gate: JaCoCo ≥ 80% de linhas em `domain` + `application`; build falha abaixo disso. Dados de teste sempre sintéticos (`@example.com`).

## 11. Rastreabilidade PRD → spec

| PRD | Spec |
|---|---|
| F1–F2 | §3.2, §3.3, §5 |
| F3, F7 | §3.2 `hire`, §4, §6 |
| F4–F5 | §4, §5.2 |
| F6, F8 | §3.2 `deactivate`, §6 |
| F9 | §6.4, §7 |
| RNF | §2, §9, §10 |

## 12. Questões em aberto

1. Formato real do código de centro de custo (assumido `CC-NNNN`).
2. Busca por departamento por nome (como no enunciado) ou por id? Mantido por nome; avaliar `departmentId` como alternativa.
3. Retenção do `outbox_events` publicado (proposta: limpeza após 7 dias).

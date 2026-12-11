> Plano versionado em 2026-12-10 21:48 (-03). Status: aprovado ("divida com subagentes ... pode seguir").

# Plano — Fases 3 a 6 com subagentes em paralelo

## Contexto
Restam: domínio e casos de uso (Fase 3), JPA + REST (Fase 4), README + CI (Fase 5) e o fechamento do `AI_USAGE.md` (Fase 6).
O humano pediu execução paralela por subagentes, com o mínimo de código, Clean Code, hexagonal, YAGNI e KISS, e também:
`CLAUDE.md` do projeto, evals de acionamento das skills e o `AI_USAGE.md` completo.

## Etapas
1. **Base compartilhada (agente principal, antes da onda paralela)** — evita que dois subagentes editem o mesmo arquivo:
   - `CLAUDE.md` com as regras do projeto (os subagentes leem antes de começar);
   - `domain.shared`: ids (`DepartmentId`, `PositionId`, `EmployeeId`) e exceções-base por categoria
     (`DomainValidationException` 400, `NotFoundException` 404, `ConflictException` 409, `InvalidReferenceException` 422);
   - port `TransactionRunner` (use cases abrem transação sem conhecer Spring) + adapter;
   - `ApiExceptionHandler` (Problem Details) que mapeia as categorias — subagentes só criam subclasses.
   - Commit da base (com aprovação humana): as worktrees partem do último commit.
2. **Onda paralela (subagentes em worktrees isoladas, sem commit):**
   - **A** — F1/F2: `Department`, `Position`, VOs, use cases, JPA, REST, testes.
   - **B** — F3–F6: `Employee`, VOs, use cases (cadastro e desativação gravam `employees` + `outbox_events` na mesma
     transação), JPA, REST, paginação, testes. Verifica departamento/cargo por um port próprio
     (`EmployeeReferences`), sem depender do código de A.
   - **C** — `README.md` com diagrama, CI (GitHub Actions: `mvn verify` + gitleaks) e evals de acionamento das skills.
3. **Integração (agente principal):** junta as worktrees, roda `make verify`, revisa contra o `CLAUDE.md`, sobe no
   Compose e testa os endpoints com curl.
4. **Fase 6:** roda os evals possíveis, fecha `AI_USAGE.md` (§6, §9, §10) e registra a sessão.
5. Commits separados por assunto, só após aprovação.

## Regras para os subagentes
Cada um recebe: escopo exato de arquivos, seções do PRD/spec, skills a seguir, e a proibição de editar arquivos
fora do seu escopo e de fazer commit.

## Verificação
`make verify` verde (unit + ArchUnit + JaCoCo ≥ 80% + Testcontainers); `make up` + curl dos 6 endpoints; evento de
cadastro e de desativação chegando em `employee_events`.

# PRD — Serviço de Gente & Gestão

> Status: rascunho v1 · Data: 2026-12-10 · Documento de produto (o "o quê" e o "porquê").
> O "como" fica em [`spec.md`](spec.md) e as decisões em [`adr/`](adr/).

## 1. Problema

A área de Gente & Gestão mantém o cadastro de colaboradores, departamentos e cargos em planilhas e sistemas
desconectados. Isso gera três dores:

1. **Cadastro inconsistente:** colaborador ligado a departamento ou cargo que não existe, e emails duplicados.
2. **Sem rastreabilidade:** não há histórico de quando alguém foi admitido ou desativado, nem de quem mudou o quê.
3. **Integração cara:** cada sistema que precisa saber de uma admissão ou desligamento (folha, acessos,
   benefícios) faz consulta direta, o que cria acoplamento.

## 2. Objetivo

Um serviço único, com fonte da verdade para colaboradores, departamentos e cargos, que:

- valida as regras de cadastro no próprio domínio;
- publica **eventos de domínio assíncronos** a cada mudança relevante, para que outros sistemas reajam sem acoplamento;
- guarda um **histórico de mudanças** consultável.

## 3. Personas

| Persona | Necessidade |
|---|---|
| **Analista de RH** | Cadastrar e desativar colaboradores, listar e buscar por departamento. |
| **Gestor(a) de RH** | Manter a estrutura de departamentos (com centro de custo) e cargos (com nível). |
| **Sistemas consumidores** (folha, acessos, benefícios) | Saber de admissões e mudanças de status sem consultar o serviço o tempo todo. |
| **Auditoria / Compliance** | Ver o histórico de eventos de cada colaborador. |

## 4. Escopo (MVP)

| ID | Capacidade | Endpoint |
|---|---|---|
| F1 | Cadastrar departamento | `POST /api/v1/departments` |
| F2 | Cadastrar cargo | `POST /api/v1/positions` |
| F3 | Cadastrar colaborador | `POST /api/v1/employees` |
| F4 | Listar colaboradores | `GET /api/v1/employees` |
| F5 | Buscar colaboradores por departamento | `GET /api/v1/employees/search?department={nome}` |
| F6 | Desativar colaborador | `DELETE /api/v1/employees/{id}` |
| F7 | Publicar `EmployeeCreatedEvent` ao cadastrar colaborador | assíncrono |
| F8 | Publicar `EmployeeStatusChangedEvent` ao desativar colaborador | assíncrono |
| F9 | Consumir os eventos: log estruturado e histórico em `employee_events` | assíncrono |

> Os paths do gist (`/employees`, ...) foram mantidos, com prefixo de versão `/api/v1` (ver [ADR 0004](adr/0004-versionamento-api.md)).

## 5. Fora de escopo (MVP)

- Autenticação e autorização (o serviço assume que roda atrás de um gateway). Fica registrado como risco.
- Edição de colaborador, departamento ou cargo (PUT/PATCH).
- Reativação de colaborador.
- Exclusão física de qualquer registro.
- Endpoint de consulta do histórico (`employee_events` é gravado, mas a exposição via API fica para depois).
- Front-end.

## 6. Critérios de aceite

### F1 — Cadastrar departamento
- Dado nome e código de centro de custo válidos, retorna **201** com o departamento e header `Location`.
- Nome repetido (ignorando maiúsculas/minúsculas e espaços nas pontas) retorna **409**.
- Nome vazio ou centro de custo fora do formato retorna **400** com os campos inválidos.

### F2 — Cadastrar cargo
- Dado título e nível (`JUNIOR`, `PLENO`, `SENIOR`) válidos, retorna **201**.
- Mesma combinação título + nível já existente retorna **409**.
- Nível fora da lista retorna **400**.

### F3 — Cadastrar colaborador
- Dados válidos, com departamento e cargo existentes, retornam **201**, com status `ACTIVE` e `createdAt` preenchido pelo servidor.
- Email já usado por outro colaborador (ativo ou inativo) retorna **409**.
- Departamento ou cargo inexistente retorna **422**.
- Email mal formado ou nome vazio retorna **400**.
- Após o 201, um `EmployeeCreatedEvent` é publicado (F7). Se o cadastro falhar, nenhum evento é publicado.

### F4 — Listar colaboradores
- Retorna **200** com lista paginada (`page`, `size`, padrão 20, máximo 100), ordenada por nome.
- Inclui ativos e inativos; aceita filtro opcional `status`.

### F5 — Buscar por departamento
- `department` obrigatório; a comparação com o nome do departamento ignora maiúsculas/minúsculas.
- Departamento inexistente retorna **200** com lista vazia (busca, não recurso).
- Sem o parâmetro, retorna **400**.

### F6 — Desativar colaborador
- Colaborador ativo passa para `INACTIVE`, retorna **204** e publica `EmployeeStatusChangedEvent` (F8).
- Colaborador já inativo retorna **204** sem novo evento (operação idempotente).
- Id inexistente retorna **404**.
- O registro **não** é apagado (ver [ADR 0005](adr/0005-delete-como-desativacao.md)).

### F7/F8 — Eventos
- Evento só é publicado se a transação de negócio confirmar (sem evento "fantasma" nem evento perdido).
- Entrega **pelo menos uma vez**; cada evento tem `eventId` único.

### F9 — Consumo
- Cada evento consumido gera um log estruturado (JSON) e uma linha em `employee_events`.
- Reprocessar o mesmo `eventId` não duplica a linha (consumidor idempotente).
- Logs e eventos **não** carregam email nem nome do colaborador; só identificadores (LGPD).

## 7. Requisitos não funcionais

| Tema | Requisito |
|---|---|
| Qualidade | Cobertura ≥ 80% (domínio e aplicação); testes de integração com banco real. |
| Arquitetura | Domínio sem dependência de framework, verificado por teste automatizado. |
| Operação | Roda com e sem Docker; health check via Actuator; logs estruturados. |
| Privacidade | Dados pessoais (nome, email) fora de logs e de payload de evento. Testes só com dados sintéticos. |
| Documentação | OpenAPI/Swagger publicado pelo serviço. |

## 8. Métricas de sucesso

- 0 colaboradores com email duplicado ou referência inválida.
- 100% das admissões e desativações com evento correspondente em `employee_events`.
- Um novo consumidor de eventos pode ser adicionado sem alterar o código de cadastro.

## 9. Riscos e premissas

| Risco / premissa | Tratamento |
|---|---|
| Sem autenticação no MVP | Documentado; serviço deve ficar atrás de gateway. |
| Kafka indisponível | Outbox guarda os eventos até a publicação ([ADR 0002](adr/0002-kafka-com-outbox.md)). |
| Consumo duplicado | Idempotência por `eventId`. |
| Busca por nome de departamento é frágil | Mantida por exigência do enunciado; documentada na spec. |

# ADR 0002 — Eventos via Kafka com Transactional Outbox

- **Status:** aceito
- **Data:** 2026-12-10

## Contexto
O enunciado exige mensageria assíncrona (Kafka é a opção preferida) com `EmployeeCreatedEvent` e
`EmployeeStatusChangedEvent`, e lista o Outbox como diferencial. O PRD exige que um evento só exista se a transação
de negócio confirmar, e que nenhum evento se perca (F7/F8). Publicar no Kafka dentro da transação do banco gera o
problema de *dual write*: o banco pode confirmar e o Kafka falhar, ou o contrário.

## Decisão
- O use case grava o aggregate **e** os eventos de domínio na tabela `outbox_events`, na **mesma transação**.
- Um relay agendado lê os eventos pendentes, publica no Kafka (tópico `gente-gestao.employee-events.v1`, chave
  `employeeId`) e marca `published_at`.
- A garantia resultante é **at-least-once**; os consumidores são idempotentes por `eventId` (`employee_events.event_id UNIQUE`).
- A publicação passa por um port `EventPublisher`. No perfil `local` o adapter usa Spring Events com `@Async`,
  para rodar sem Kafka nem Docker.
- Falhas de consumo: 3 tentativas com backoff e depois dead-letter topic.

## Alternativas consideradas
| Alternativa | Por que não |
|---|---|
| Só Spring Events + `@Async` | Simples, mas os eventos ficam em memória e se perdem num restart; não integra com outros sistemas. Mantido apenas no perfil `local`. |
| Publicar no Kafka direto no use case | Dual write: evento perdido ou "fantasma". |
| `@TransactionalEventListener(AFTER_COMMIT)` publicando no Kafka | Evita evento fantasma, mas ainda perde o evento se o processo cair entre o commit e a publicação. |
| Debezium/CDC lendo o outbox | Robusto, mas pesado demais para o escopo (Kafka Connect + configuração extra). Caminho natural de evolução. |
| RabbitMQ | Atenderia, mas Kafka é o preferido do enunciado e oferece ordenação por chave e replay. |

## Consequências
- Positivas: nenhum evento perdido ou fantasma; o Kafka pode ficar fora do ar sem bloquear cadastros; novos consumidores entram sem mexer no cadastro.
- Negativas: latência de até ~1 s (intervalo do relay); duplicatas possíveis (tratadas no consumidor); tabela de outbox precisa de limpeza.
- Operação: métrica `outbox.pending` para detectar relay parado.

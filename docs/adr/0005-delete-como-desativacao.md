# ADR 0005 — `DELETE /employees/{id}` desativa o colaborador (exclusão lógica)

- **Status:** aceito
- **Data:** 2026-12-10

## Contexto
O enunciado define `DELETE /employees/{id}` e, ao mesmo tempo, exige `EmployeeStatusChangedEvent` "ao desativar um
funcionário". A entidade tem o campo `status`. Apagar fisicamente o registro perderia o histórico exigido por
auditoria e quebraria a referência dos eventos já publicados.

## Decisão
- `DELETE /api/v1/employees/{id}` muda o status para `INACTIVE` (via `Employee.deactivate()`) e responde **204**.
- Publica `EmployeeStatusChangedEvent` (`ACTIVE → INACTIVE`).
- É idempotente: colaborador já inativo responde 204 sem novo evento.
- Id inexistente responde 404.
- O email de um colaborador inativo continua reservado (não pode ser reutilizado), preservando a unicidade histórica.

## Alternativas consideradas
| Alternativa | Por que não |
|---|---|
| Exclusão física | Perde histórico e auditoria; eventos passam a apontar para um id inexistente; não há "desativação" a notificar. |
| `PATCH /employees/{id}` com `{"status":"INACTIVE"}` | Mais expressivo, mas não é o endpoint pedido. Pode ser adicionado depois junto com reativação. |

## Consequências
- Positivas: histórico preservado; semântica alinhada ao evento exigido; operação segura de repetir.
- Negativas: `DELETE` com semântica de desativação precisa estar documentado no Swagger e no README.
- Futuro: reativação e direito ao esquecimento (LGPD — anonimização) ficam fora do MVP e exigirão ADR próprio.

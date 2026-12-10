# ADR 0004 — Versionamento da API pela URI (`/api/v1`)

- **Status:** aceito
- **Data:** 2026-12-10

## Contexto
O enunciado lista versionamento de API (URI ou header) como diferencial. Os paths pedidos são `/employees`,
`/departments` e `/positions`.

## Decisão
- Todos os endpoints ficam sob `/api/v1` (ex.: `POST /api/v1/employees`), mantendo os nomes de recurso do enunciado.
- Mudança incompatível de contrato gera `/api/v2`, convivendo com a v1 durante a migração dos clientes.
- Mudanças compatíveis (campo opcional novo) não mudam a versão.
- Os eventos seguem a mesma ideia com `eventVersion` no envelope e sufixo `.v1` no tópico.

## Alternativas consideradas
| Alternativa | Por que não |
|---|---|
| Header (`Accept: application/vnd...v1+json`) | Mais "puro", mas pior de testar com curl/Swagger e de rotear em gateways. |
| Sem versionamento | Qualquer quebra de contrato afeta todos os clientes de uma vez. |

## Consequências
- Positivas: versão explícita no Swagger, nos logs de acesso e no gateway.
- Negativas: a URI muda entre versões; controllers da v2 precisarão coexistir com os da v1.

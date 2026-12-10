---
name: spec-to-slices
description: Quebra o PRD e a spec em fatias verticais pequenas, cada uma com critério de aceite e skills a usar. Use ANTES de escrever qualquer código de uma feature, ou quando pedirem "o que fazer a seguir". Recusa gerar código sem spec correspondente.
---

# spec-to-slices

## Objetivo
Transformar `docs/prd.md` + `docs/spec.md` em uma lista ordenada de fatias implementáveis em um PR cada.
É a porta de entrada do kit: nenhuma outra skill gera código sem uma fatia vinda daqui.

## Entradas
- `docs/prd.md` (IDs F1..F9 e critérios de aceite)
- `docs/spec.md` (seções numeradas)
- Plano vigente mais recente em `docs/plans/`

## Passos
1. Ler PRD, spec e o plano mais recente. Se a funcionalidade pedida não estiver no PRD **e** na spec, **pare** e
   responda: "Não há spec para isso. Proponha a mudança em `docs/spec.md` primeiro." Não gere código.
2. Para cada fatia, produzir:
   - `ID` (ex.: `S03`), título, IDs do PRD e seções da spec atendidas;
   - critérios de aceite copiados/derivados do PRD (verificáveis por teste);
   - skills a usar, na ordem (ex.: `domain-modeling` → `persistence-migration` → `hexagonal-slice` → `test-writer`);
   - dependências entre fatias;
   - tamanho estimado (P/M/G). G deve ser quebrada.
3. Ordenar: domínio antes de adapters; cadastros (F1, F2) antes de F3; eventos (F7–F9) depois do fluxo síncrono.
4. Se encontrar ambiguidade ou contradição na spec, listá-la em "Questões" e **não** decidir sozinho.

## Saída
Uma tabela de fatias + lista de questões em aberto. Se pedido, salvar em
`docs/plans/AAAA-MM-DD-HHMM-fatias-<assunto>.md` (convenção em `docs/plans/README.md`).

## Regras
- Nunca inventar requisito. Tudo rastreável a um ID do PRD ou seção da spec.
- Uma fatia = um PR revisável (idealmente < 400 linhas de diff, sem contar testes).
- Não escrever código nesta skill.

## Conexões
Alimenta: `domain-modeling`, `hexagonal-slice`, `domain-event`, `persistence-migration`, `test-writer`.
Decisões novas descobertas aqui → `adr-writer`.

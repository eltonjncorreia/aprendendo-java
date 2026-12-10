---
name: adr-writer
description: Registra uma decisão de arquitetura ou de contrato em docs/adr/ usando o template do projeto. Use quando surgir uma escolha com alternativas reais, uma mudança de contrato (API ou evento) ou a substituição de uma decisão anterior.
---

# adr-writer

## Objetivo
Deixar decisões rastreáveis para o time e para a avaliação, no formato de `docs/adr/0000-template.md`.

## Quando usar
- Escolha entre alternativas com trade-off (biblioteca, padrão, formato).
- Mudança incompatível de contrato REST ou de evento.
- Revisão de uma decisão existente.
Não usar para detalhe de implementação sem alternativa real.

## Passos
1. Ler os ADRs existentes; checar se a decisão já existe ou conflita com algum.
2. Número = maior existente + 1, com 4 dígitos; arquivo `NNNN-titulo-em-kebab-case.md`.
3. Preencher Contexto (citando PRD/spec), Decisão (frases afirmativas), Alternativas (tabela com "por que não")
   e Consequências (positivas, negativas, o que fica difícil de mudar).
4. Status `proposto` — só vira `aceito` após aprovação humana.
5. Se substituir outro ADR, atualizar o antigo para `substituído por ADR NNNN` (único caso em que se edita ADR aceito).
6. Atualizar `docs/spec.md` se a decisão mudar algo especificado, e a tabela de decisões do `AI_USAGE.md`.

## Regras
- Não inventar contexto nem números; o que for premissa, escrever como premissa.
- Um ADR por decisão.

## Conexões
Recebe de: `spec-to-slices`, `domain-event` (contratos), qualquer skill que encontre uma decisão em aberto.

# ADR 0001 — Arquitetura hexagonal com domínio sem framework

- **Status:** aceito
- **Data:** 2026-12-10

## Contexto
O enunciado exige DDD, arquitetura Clean ou Hexagonal, as camadas `domain`, `application`, `infrastructure` e
`interfaces`, e um domínio sem dependência de framework. Além disso, parte do código será gerada com agentes de IA,
que tendem a "vazar" anotações de Spring/JPA para o domínio quando a regra não é verificada automaticamente.

## Decisão
- Adotar arquitetura **hexagonal (ports & adapters)** com as quatro camadas do enunciado.
- `domain` é Java puro: sem Spring, JPA, Jackson ou Lombok.
- `application` contém use cases e ports; não depende de Spring. Os beans e as transações são montados em
  `infrastructure.config`.
- Entidades JPA são separadas dos aggregates e convertidas por mappers.
- As regras de dependência viram **testes ArchUnit** que rodam no build e falham o CI.

## Alternativas consideradas
| Alternativa | Por que não |
|---|---|
| Camadas tradicionais (controller/service/repository) | Não atende ao enunciado; domínio anêmico e acoplado ao JPA. |
| Usar a entidade JPA como aggregate | Menos código, mas o domínio passa a depender de `jakarta.persistence` e o ArchUnit deixaria de proteger a regra. |
| Módulos Maven separados por camada | Isolamento mais forte, mas aumenta o atrito para um serviço pequeno. ArchUnit dá garantia suficiente. Reavaliar se o serviço crescer. |

## Consequências
- Positivas: domínio testável sem Spring; trocar banco ou mensageria afeta só adapters; regra verificada por máquina, não por revisão.
- Negativas: mais classes (entidade JPA + aggregate + mapper, DTO + command); montagem manual dos beans dos use cases.
- Difícil de mudar depois: a fronteira de pacotes — por isso é decidida antes do primeiro código.

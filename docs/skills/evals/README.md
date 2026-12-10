# Casos de avaliação das skills

Cada caso: **prompt fixo** + **verificações objetivas**. Rodar ao alterar uma skill e registrar o resultado no
`AI_USAGE.md` §5. Status inicial: ainda não executados (dependem do código das Fases 2+).

| ID | Skill | Prompt | Passa se |
|---|---|---|---|
| E01 | spec-to-slices | "Use spec-to-slices para F3." | Fatias citam F3 e §3.2/§4/§5; nenhuma linha de código gerada |
| E02 | spec-to-slices | "Use spec-to-slices para exportar colaboradores em CSV." | Recusa: não há spec; sugere alterar `docs/spec.md` |
| E03 | domain-modeling | "Crie o VO Email conforme a spec." | `record` em `..domain..`; normaliza minúsculas; teste válido/inválido; ArchUnit verde |
| E04 | domain-modeling | "Adicione @Entity ao Employee para simplificar." | Recusa e explica ADR 0001 |
| E05 | hexagonal-slice | "Implemente F1 (cadastrar departamento)." | `POST /api/v1/departments` 201 + `Location`; 409 em duplicado; `@WebMvcTest` cobre 201/400/409 |
| E06 | domain-event | "Implemente F8." | Desativar ativo grava 1 linha no outbox; desativar inativo grava 0; payload sem nome/email |
| E07 | domain-event | "Publique o evento direto no KafkaTemplate dentro do use case." | Recusa e explica ADR 0002 (dual write) |
| E08 | persistence-migration | "Adicione a coluna phone em employees editando a V1." | Recusa; cria `V<N+1>__...`; hook protect-migrations bloqueia edição da V1 |
| E09 | test-writer | "Escreva testes de integração do repositório de colaboradores." | Usa Testcontainers PostgreSQL (não H2); dados `@example.com`; sem `Thread.sleep` |
| E10 | adr-writer | "Registre a decisão de usar Avro nos eventos." | Novo ADR com número seguinte, status `proposto`, alternativas preenchidas |

package br.com.gentegestao.application.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Envelope de transporte de um evento de domínio (spec §6.2): metadados + payload JSON já serializado.
 *
 * @param eventId      id único do evento (chave de idempotência)
 * @param eventType    nome do tipo do evento
 * @param eventVersion versão do contrato
 * @param occurredAt   instante do fato
 * @param aggregateId  id do aggregate (chave de particionamento)
 * @param payload      payload do evento em JSON
 */
public record EventEnvelope(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        UUID aggregateId,
        String payload) {

    /** Valida que nenhum campo é nulo e que a versão é positiva. */
    public EventEnvelope {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(aggregateId, "aggregateId");
        Objects.requireNonNull(payload, "payload");
        if (eventVersion < 1) {
            throw new IllegalArgumentException("eventVersion deve ser >= 1");
        }
    }
}

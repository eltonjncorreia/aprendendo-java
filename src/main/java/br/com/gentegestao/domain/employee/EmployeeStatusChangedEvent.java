package br.com.gentegestao.domain.employee;

import br.com.gentegestao.domain.event.DomainEvent;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Publicado quando o status de um colaborador muda, por exemplo na desativação (PRD F8, spec §6.3).
 *
 * @param eventId        id único do evento
 * @param occurredAt     instante da mudança
 * @param employeeId     colaborador afetado
 * @param previousStatus status anterior
 * @param newStatus      novo status
 */
public record EmployeeStatusChangedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID employeeId,
        EmployeeStatus previousStatus,
        EmployeeStatus newStatus) implements DomainEvent {

    /** Versão atual do contrato. */
    public static final int VERSION = 1;

    /** Valida os campos e garante que houve mudança real de status. */
    public EmployeeStatusChangedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(employeeId, "employeeId");
        Objects.requireNonNull(previousStatus, "previousStatus");
        Objects.requireNonNull(newStatus, "newStatus");
        if (previousStatus == newStatus) {
            throw new IllegalArgumentException("Status não mudou: " + newStatus);
        }
    }

    /**
     * Cria o evento de mudança de status.
     *
     * @param employeeId     colaborador
     * @param previousStatus status anterior
     * @param newStatus      novo status
     * @param clock          relógio usado para o instante do evento
     * @return o evento
     */
    public static EmployeeStatusChangedEvent of(UUID employeeId, EmployeeStatus previousStatus,
                                                EmployeeStatus newStatus, Clock clock) {
        return new EmployeeStatusChangedEvent(UUID.randomUUID(), clock.instant(), employeeId, previousStatus,
                newStatus);
    }

    @Override
    public UUID aggregateId() {
        return employeeId;
    }

    @Override
    public int eventVersion() {
        return VERSION;
    }

    @Override
    public Map<String, Object> payload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("employeeId", employeeId.toString());
        payload.put("previousStatus", previousStatus.name());
        payload.put("newStatus", newStatus.name());
        return payload;
    }
}

package br.com.gentegestao.domain.employee;

import br.com.gentegestao.domain.event.DomainEvent;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Publicado quando um colaborador é cadastrado (PRD F7, spec §6.3).
 *
 * @param eventId      id único do evento
 * @param occurredAt   instante do cadastro
 * @param employeeId   colaborador cadastrado
 * @param departmentId departamento do colaborador
 * @param positionId   cargo do colaborador
 * @param status       status inicial
 */
public record EmployeeCreatedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID employeeId,
        UUID departmentId,
        UUID positionId,
        EmployeeStatus status) implements DomainEvent {

    /** Versão atual do contrato. */
    public static final int VERSION = 1;

    /** Valida que nenhum campo do contrato é nulo. */
    public EmployeeCreatedEvent {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(employeeId, "employeeId");
        Objects.requireNonNull(departmentId, "departmentId");
        Objects.requireNonNull(positionId, "positionId");
        Objects.requireNonNull(status, "status");
    }

    /**
     * Cria o evento de um colaborador recém-cadastrado, que sempre começa ativo.
     *
     * @param employeeId   colaborador
     * @param departmentId departamento
     * @param positionId   cargo
     * @param clock        relógio usado para o instante do evento
     * @return o evento
     */
    public static EmployeeCreatedEvent of(UUID employeeId, UUID departmentId, UUID positionId, Clock clock) {
        return new EmployeeCreatedEvent(UUID.randomUUID(), clock.instant(), employeeId, departmentId, positionId,
                EmployeeStatus.ACTIVE);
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
        payload.put("departmentId", departmentId.toString());
        payload.put("positionId", positionId.toString());
        payload.put("status", status.name());
        return payload;
    }
}

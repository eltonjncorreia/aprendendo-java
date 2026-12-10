package br.com.gentegestao.infrastructure.history;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.EmployeeEventHistory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Grava o histórico em {@code employee_events}. A idempotência é garantida pela constraint
 * {@code UNIQUE(event_id)}: um segundo insert do mesmo evento é ignorado.
 */
@Component
public class JdbcEmployeeEventHistory implements EmployeeEventHistory {

    private final JdbcClient jdbc;

    /** @param jdbc cliente JDBC */
    public JdbcEmployeeEventHistory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean recordIfAbsent(EventEnvelope envelope, Instant consumedAt) {
        try {
            jdbc.sql("""
                            INSERT INTO employee_events
                                (event_id, event_type, event_version, employee_id, occurred_at, payload, consumed_at)
                            VALUES (:eventId, :eventType, :eventVersion, :employeeId, :occurredAt, :payload, :consumedAt)
                            """)
                    .param("eventId", envelope.eventId())
                    .param("eventType", envelope.eventType())
                    .param("eventVersion", envelope.eventVersion())
                    .param("employeeId", envelope.aggregateId())
                    .param("occurredAt", envelope.occurredAt().atOffset(ZoneOffset.UTC))
                    .param("payload", envelope.payload())
                    .param("consumedAt", consumedAt.atOffset(ZoneOffset.UTC))
                    .update();
            return true;
        } catch (DuplicateKeyException duplicate) {
            return false;
        }
    }
}

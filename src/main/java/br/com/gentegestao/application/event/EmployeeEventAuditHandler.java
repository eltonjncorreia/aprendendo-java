package br.com.gentegestao.application.event;

import br.com.gentegestao.application.port.out.EmployeeEventHistory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.Objects;

/** Grava cada evento consumido no histórico {@code employee_events}, de forma idempotente (PRD F9). */
public final class EmployeeEventAuditHandler implements EmployeeEventHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EmployeeEventAuditHandler.class);

    private final EmployeeEventHistory history;
    private final Clock clock;

    /**
     * @param history port do histórico de eventos
     * @param clock   relógio para o instante de consumo
     */
    public EmployeeEventAuditHandler(EmployeeEventHistory history, Clock clock) {
        this.history = Objects.requireNonNull(history, "history");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void handle(EventEnvelope envelope) {
        boolean recorded = history.recordIfAbsent(envelope, clock.instant());
        if (!recorded) {
            LOG.atInfo()
                    .addKeyValue("eventId", envelope.eventId())
                    .addKeyValue("eventType", envelope.eventType())
                    .log("Evento duplicado ignorado pelo histórico");
        }
    }
}

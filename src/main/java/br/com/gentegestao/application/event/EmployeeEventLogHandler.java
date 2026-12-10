package br.com.gentegestao.application.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registra um log estruturado por evento consumido (PRD F9). Só identificadores: nenhum dado pessoal.
 */
public final class EmployeeEventLogHandler implements EmployeeEventHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EmployeeEventLogHandler.class);

    @Override
    public void handle(EventEnvelope envelope) {
        LOG.atInfo()
                .addKeyValue("eventId", envelope.eventId())
                .addKeyValue("eventType", envelope.eventType())
                .addKeyValue("eventVersion", envelope.eventVersion())
                .addKeyValue("employeeId", envelope.aggregateId())
                .addKeyValue("occurredAt", envelope.occurredAt())
                .log("Evento de colaborador consumido");
    }
}

package br.com.gentegestao.infrastructure.messaging.local;

import br.com.gentegestao.application.event.EmployeeEventAuditHandler;
import br.com.gentegestao.application.event.EmployeeEventLogHandler;
import br.com.gentegestao.application.event.EventEnvelope;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Consumidores in-process do perfil {@code local}; espelham os listeners Kafka. */
@Component
@ConditionalOnProperty(name = "app.messaging.type", havingValue = "spring", matchIfMissing = true)
public class LocalEmployeeEventListeners {

    private final EmployeeEventAuditHandler auditHandler;
    private final EmployeeEventLogHandler logHandler;

    /**
     * @param auditHandler consumidor do histórico
     * @param logHandler   consumidor de log
     */
    public LocalEmployeeEventListeners(EmployeeEventAuditHandler auditHandler, EmployeeEventLogHandler logHandler) {
        this.auditHandler = auditHandler;
        this.logHandler = logHandler;
    }

    /** @param envelope evento publicado */
    @Async
    @EventListener
    public void audit(EventEnvelope envelope) {
        auditHandler.handle(envelope);
    }

    /** @param envelope evento publicado */
    @Async
    @EventListener
    public void log(EventEnvelope envelope) {
        logHandler.handle(envelope);
    }
}

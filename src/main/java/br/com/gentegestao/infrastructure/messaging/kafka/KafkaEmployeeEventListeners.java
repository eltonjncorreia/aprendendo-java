package br.com.gentegestao.infrastructure.messaging.kafka;

import br.com.gentegestao.application.event.EmployeeEventAuditHandler;
import br.com.gentegestao.application.event.EmployeeEventLogHandler;
import br.com.gentegestao.infrastructure.messaging.EnvelopeJsonCodec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidores Kafka. Cada consumidor tem o próprio consumer group, então recebe todos os eventos
 * e evolui de forma independente (novo consumidor = novo método/grupo, sem mexer no cadastro).
 */
@Component
@ConditionalOnProperty(name = "app.messaging.type", havingValue = "kafka")
public class KafkaEmployeeEventListeners {

    private final EnvelopeJsonCodec codec;
    private final EmployeeEventAuditHandler auditHandler;
    private final EmployeeEventLogHandler logHandler;

    /**
     * @param codec        conversor do envelope
     * @param auditHandler consumidor do histórico
     * @param logHandler   consumidor de log
     */
    public KafkaEmployeeEventListeners(EnvelopeJsonCodec codec, EmployeeEventAuditHandler auditHandler,
                                       EmployeeEventLogHandler logHandler) {
        this.codec = codec;
        this.auditHandler = auditHandler;
        this.logHandler = logHandler;
    }

    /** @param message evento recebido */
    @KafkaListener(id = "employee-events-audit", topics = "${app.messaging.topic}", groupId = "gente-gestao-audit")
    public void audit(String message) {
        auditHandler.handle(codec.decode(message));
    }

    /** @param message evento recebido */
    @KafkaListener(id = "employee-events-log", topics = "${app.messaging.topic}", groupId = "gente-gestao-log")
    public void log(String message) {
        logHandler.handle(codec.decode(message));
    }
}

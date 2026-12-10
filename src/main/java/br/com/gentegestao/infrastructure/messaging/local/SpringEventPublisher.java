package br.com.gentegestao.infrastructure.messaging.local;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.EventPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Publicação in-process com Spring Events, para rodar localmente sem Kafka (perfil {@code local}).
 * Os consumidores rodam de forma assíncrona ({@code @Async}).
 */
@Component
@ConditionalOnProperty(name = "app.messaging.type", havingValue = "spring", matchIfMissing = true)
public class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher events;

    /** @param events publicador de eventos do Spring */
    public SpringEventPublisher(ApplicationEventPublisher events) {
        this.events = events;
    }

    @Override
    public void publish(EventEnvelope envelope) {
        events.publishEvent(envelope);
    }
}

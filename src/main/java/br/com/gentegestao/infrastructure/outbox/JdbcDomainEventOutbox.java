package br.com.gentegestao.infrastructure.outbox;

import br.com.gentegestao.application.port.out.DomainEventOutbox;
import br.com.gentegestao.domain.event.DomainEvent;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.ZoneOffset;
import java.util.List;

/**
 * Grava eventos de domínio em {@code outbox_events}.
 *
 * <p>{@code Propagation.MANDATORY}: falha se não houver transação aberta. Isso impede, por construção,
 * gravar o evento fora da transação do aggregate (o que recriaria a escrita dupla).
 */
@Component
public class JdbcDomainEventOutbox implements DomainEventOutbox {

    private final JdbcClient jdbc;
    private final JsonMapper jsonMapper;

    /**
     * @param jdbc       cliente JDBC
     * @param jsonMapper serializador do payload
     */
    public JdbcDomainEventOutbox(JdbcClient jdbc, JsonMapper jsonMapper) {
        this.jdbc = jdbc;
        this.jsonMapper = jsonMapper;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void append(List<? extends DomainEvent> events) {
        for (DomainEvent event : events) {
            jdbc.sql("""
                            INSERT INTO outbox_events
                                (id, aggregate_id, event_type, event_version, payload, occurred_at, attempts)
                            VALUES (:id, :aggregateId, :eventType, :eventVersion, :payload, :occurredAt, 0)
                            """)
                    .param("id", event.eventId())
                    .param("aggregateId", event.aggregateId())
                    .param("eventType", event.eventType())
                    .param("eventVersion", event.eventVersion())
                    .param("payload", jsonMapper.writeValueAsString(event.payload()))
                    .param("occurredAt", event.occurredAt().atOffset(ZoneOffset.UTC))
                    .update();
        }
    }
}

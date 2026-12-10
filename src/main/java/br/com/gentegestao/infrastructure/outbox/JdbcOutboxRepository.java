package br.com.gentegestao.infrastructure.outbox;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.OutboxRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Leitura e atualização dos eventos pendentes do outbox. */
@Component
public class JdbcOutboxRepository implements OutboxRepository {

    private static final String SELECT_PENDING = """
            SELECT id, event_type, event_version, occurred_at, aggregate_id, payload
              FROM outbox_events
             WHERE published_at IS NULL
             ORDER BY seq
             LIMIT :limit
            """;

    private final JdbcClient jdbc;
    private final OutboxProperties properties;

    /**
     * @param jdbc       cliente JDBC
     * @param properties configuração do outbox
     */
    public JdbcOutboxRepository(JdbcClient jdbc, OutboxProperties properties) {
        this.jdbc = jdbc;
        this.properties = properties;
    }

    @Override
    public List<EventEnvelope> findPending(int limit) {
        String sql = properties.skipLocked() ? SELECT_PENDING + " FOR UPDATE SKIP LOCKED" : SELECT_PENDING;
        return jdbc.sql(sql)
                .param("limit", limit)
                .query((rs, rowNum) -> new EventEnvelope(
                        rs.getObject("id", UUID.class),
                        rs.getString("event_type"),
                        rs.getInt("event_version"),
                        rs.getObject("occurred_at", OffsetDateTime.class).toInstant(),
                        rs.getObject("aggregate_id", UUID.class),
                        rs.getString("payload")))
                .list();
    }

    @Override
    public void markPublished(UUID eventId, Instant publishedAt) {
        jdbc.sql("UPDATE outbox_events SET published_at = :publishedAt WHERE id = :id")
                .param("publishedAt", publishedAt.atOffset(ZoneOffset.UTC))
                .param("id", eventId)
                .update();
    }

    @Override
    public void markFailed(UUID eventId) {
        jdbc.sql("UPDATE outbox_events SET attempts = attempts + 1 WHERE id = :id")
                .param("id", eventId)
                .update();
    }

    /** @return quantidade de eventos ainda não publicados (métrica {@code outbox.pending}) */
    public long countPending() {
        return jdbc.sql("SELECT COUNT(*) FROM outbox_events WHERE published_at IS NULL")
                .query(Long.class)
                .single();
    }
}

package br.com.gentegestao.integration;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.DomainEventOutbox;
import br.com.gentegestao.domain.employee.EmployeeCreatedEvent;
import br.com.gentegestao.domain.employee.EmployeeStatus;
import br.com.gentegestao.domain.employee.EmployeeStatusChangedEvent;
import br.com.gentegestao.infrastructure.messaging.EnvelopeJsonCodec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * Outbox de ponta a ponta no perfil prod: PostgreSQL (com SKIP LOCKED) → relay → Kafka → consumidores
 * → {@code employee_events}.
 */
@SpringBootTest(properties = {"app.outbox.relay.interval-ms=200", "DB_PASSWORD=unused"})
@ActiveProfiles("prod")
@Import(TestcontainersConfiguration.class)
class OutboxKafkaIT {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    DomainEventOutbox outbox;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    KafkaTemplate<String, String> kafka;
    @Autowired
    EnvelopeJsonCodec codec;
    @Value("${app.messaging.topic}")
    String topic;

    private final Clock clock = Clock.systemUTC();

    @Test
    void eventosConfirmadosChegamAoHistoricoPeloKafka() {
        UUID employeeId = UUID.randomUUID();
        var created = EmployeeCreatedEvent.of(employeeId, UUID.randomUUID(), UUID.randomUUID(), clock);
        var deactivated = EmployeeStatusChangedEvent.of(employeeId, EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE,
                clock);

        transaction.executeWithoutResult(status -> outbox.append(List.of(created, deactivated)));

        await().atMost(TIMEOUT).untilAsserted(() -> {
            assertThat(historyCount(created.eventId())).isEqualTo(1);
            assertThat(historyCount(deactivated.eventId())).isEqualTo(1);
        });
        assertThat(jdbc.sql("SELECT COUNT(*) FROM outbox_events WHERE aggregate_id = :id AND published_at IS NULL")
                .param("id", employeeId).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("SELECT payload FROM employee_events WHERE event_id = :id")
                .param("id", created.eventId()).query(String.class).single())
                .contains("\"status\":\"ACTIVE\"")
                .doesNotContain("email");
    }

    @Test
    void rollbackNaoPublicaEvento() {
        var event = EmployeeCreatedEvent.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);

        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            outbox.append(List.of(event));
            throw new IllegalStateException("falha no cadastro");
        })).isInstanceOf(IllegalStateException.class);

        // Um evento confirmado depois serve de marcador: quando ele chega, o rollback já teria chegado se existisse.
        var marker = EmployeeCreatedEvent.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);
        transaction.executeWithoutResult(status -> outbox.append(List.of(marker)));
        await().atMost(TIMEOUT).until(() -> historyCount(marker.eventId()) == 1);

        assertThat(historyCount(event.eventId())).isZero();
    }

    @Test
    void mesmoEventoEntregueDuasVezesGeraUmaLinha() throws Exception {
        var event = EmployeeCreatedEvent.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);
        String message = codec.encode(new EventEnvelope(event.eventId(), event.eventType(), event.eventVersion(),
                event.occurredAt(), event.aggregateId(), "{\"status\":\"ACTIVE\"}"));

        kafka.send(topic, event.aggregateId().toString(), message).get();
        kafka.send(topic, event.aggregateId().toString(), message).get();

        var marker = EmployeeCreatedEvent.of(event.aggregateId(), UUID.randomUUID(), UUID.randomUUID(), clock);
        transaction.executeWithoutResult(status -> outbox.append(List.of(marker)));
        await().atMost(TIMEOUT).until(() -> historyCount(marker.eventId()) == 1);

        assertThat(historyCount(event.eventId())).isEqualTo(1);
    }

    private long historyCount(UUID eventId) {
        return jdbc.sql("SELECT COUNT(*) FROM employee_events WHERE event_id = :id")
                .param("id", eventId).query(Long.class).single();
    }
}

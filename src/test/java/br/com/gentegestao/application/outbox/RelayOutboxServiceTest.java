package br.com.gentegestao.application.outbox;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.EventPublicationException;
import br.com.gentegestao.application.port.out.EventPublisher;
import br.com.gentegestao.application.port.out.OutboxRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RelayOutboxServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T13:00:00Z");

    private final FakeOutbox outbox = new FakeOutbox();
    private final FakePublisher publisher = new FakePublisher();
    private final RelayOutboxService relay =
            new RelayOutboxService(outbox, publisher, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void publicaPendentesEmOrdemEMarcaComoPublicados() {
        EventEnvelope first = outbox.add();
        EventEnvelope second = outbox.add();

        RelayResult result = relay.relayPendingEvents(10);

        assertThat(result).isEqualTo(new RelayResult(2, 2, false));
        assertThat(publisher.published).containsExactly(first, second);
        assertThat(outbox.publishedAt).containsEntry(first.eventId(), NOW).containsEntry(second.eventId(), NOW);
    }

    @Test
    void paraNoPrimeiroErroParaNaoInverterAOrdem() {
        EventEnvelope first = outbox.add();
        EventEnvelope failing = outbox.add();
        EventEnvelope third = outbox.add();
        publisher.failOn = Set.of(failing.eventId());

        RelayResult result = relay.relayPendingEvents(10);

        assertThat(result).isEqualTo(new RelayResult(3, 1, true));
        assertThat(publisher.published).containsExactly(first);
        assertThat(outbox.publishedAt).containsOnlyKeys(first.eventId());
        assertThat(outbox.attempts).containsEntry(failing.eventId(), 1);
        assertThat(outbox.attempts).doesNotContainKey(third.eventId());
    }

    @Test
    void eventoQueFalhouEPublicadoNaRodadaSeguinte() {
        EventEnvelope event = outbox.add();
        publisher.failOn = Set.of(event.eventId());
        relay.relayPendingEvents(10);

        publisher.failOn = Set.of();
        RelayResult result = relay.relayPendingEvents(10);

        assertThat(result).isEqualTo(new RelayResult(1, 1, false));
        assertThat(outbox.publishedAt).containsKey(event.eventId());
    }

    @Test
    void respeitaOTamanhoDoLote() {
        outbox.add();
        outbox.add();
        outbox.add();

        assertThat(relay.relayPendingEvents(2)).isEqualTo(new RelayResult(2, 2, false));
    }

    @Test
    void semPendentesNaoPublicaNada() {
        assertThat(relay.relayPendingEvents(10)).isEqualTo(new RelayResult(0, 0, false));
        assertThat(publisher.published).isEmpty();
    }

    @Test
    void loteInvalidoERecusado() {
        assertThatThrownBy(() -> relay.relayPendingEvents(0)).isInstanceOf(IllegalArgumentException.class);
    }

    private static final class FakeOutbox implements OutboxRepository {
        private final Map<UUID, EventEnvelope> pending = new LinkedHashMap<>();
        private final Map<UUID, Instant> publishedAt = new HashMap<>();
        private final Map<UUID, Integer> attempts = new HashMap<>();

        EventEnvelope add() {
            EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(), "EmployeeCreatedEvent", 1, NOW,
                    UUID.randomUUID(), "{}");
            pending.put(envelope.eventId(), envelope);
            return envelope;
        }

        @Override
        public List<EventEnvelope> findPending(int limit) {
            return pending.values().stream().limit(limit).toList();
        }

        @Override
        public void markPublished(UUID eventId, Instant at) {
            pending.remove(eventId);
            publishedAt.put(eventId, at);
        }

        @Override
        public void markFailed(UUID eventId) {
            attempts.merge(eventId, 1, Integer::sum);
        }
    }

    private static final class FakePublisher implements EventPublisher {
        private final List<EventEnvelope> published = new ArrayList<>();
        private Set<UUID> failOn = Set.of();

        @Override
        public void publish(EventEnvelope envelope) {
            if (failOn.contains(envelope.eventId())) {
                throw new EventPublicationException("broker indisponível", new RuntimeException());
            }
            published.add(envelope);
        }
    }
}

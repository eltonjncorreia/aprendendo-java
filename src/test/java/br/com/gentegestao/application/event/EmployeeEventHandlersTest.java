package br.com.gentegestao.application.event;

import br.com.gentegestao.application.port.out.EmployeeEventHistory;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeEventHandlersTest {

    private static final Instant NOW = Instant.parse("2026-12-10T13:00:00Z");

    private final FakeHistory history = new FakeHistory();
    private final EmployeeEventAuditHandler audit =
            new EmployeeEventAuditHandler(history, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void auditoriaGravaEventoComInstanteDeConsumo() {
        EventEnvelope envelope = envelope();

        audit.handle(envelope);

        assertThat(history.records).containsEntry(envelope.eventId(), NOW);
    }

    @Test
    void auditoriaToleraEventoDuplicado() {
        EventEnvelope envelope = envelope();

        audit.handle(envelope);
        assertThatCode(() -> audit.handle(envelope)).doesNotThrowAnyException();

        assertThat(history.records).hasSize(1);
    }

    @Test
    void logNaoFalhaParaEventoValido() {
        assertThatCode(() -> new EmployeeEventLogHandler().handle(envelope())).doesNotThrowAnyException();
    }

    @Test
    void envelopeRecusaVersaoInvalida() {
        assertThatThrownBy(() -> new EventEnvelope(UUID.randomUUID(), "EmployeeCreatedEvent", 0, NOW,
                UUID.randomUUID(), "{}")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void envelopeRecusaCampoNulo() {
        assertThatThrownBy(() -> new EventEnvelope(UUID.randomUUID(), null, 1, NOW, UUID.randomUUID(), "{}"))
                .isInstanceOf(NullPointerException.class);
    }

    private static EventEnvelope envelope() {
        return new EventEnvelope(UUID.randomUUID(), "EmployeeCreatedEvent", 1, NOW, UUID.randomUUID(), "{}");
    }

    private static final class FakeHistory implements EmployeeEventHistory {
        private final Map<UUID, Instant> records = new HashMap<>();

        @Override
        public boolean recordIfAbsent(EventEnvelope envelope, Instant consumedAt) {
            return records.putIfAbsent(envelope.eventId(), consumedAt) == null;
        }
    }
}

package br.com.gentegestao.infrastructure.messaging;

import br.com.gentegestao.application.event.EventEnvelope;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EnvelopeJsonCodecTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final EnvelopeJsonCodec codec = new EnvelopeJsonCodec(mapper);

    @Test
    void idaEVoltaPreservaOEnvelope() {
        EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(), "EmployeeStatusChangedEvent", 1,
                Instant.parse("2026-12-10T13:00:00Z"), UUID.randomUUID(),
                "{\"employeeId\":\"x\",\"previousStatus\":\"ACTIVE\",\"newStatus\":\"INACTIVE\"}");

        assertThat(codec.decode(codec.encode(envelope))).isEqualTo(envelope);
    }

    @Test
    void payloadVaiComoObjetoJsonENaoComoTexto() {
        EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(), "EmployeeCreatedEvent", 1,
                Instant.parse("2026-12-10T13:00:00Z"), UUID.randomUUID(), "{\"status\":\"ACTIVE\"}");

        assertThat(mapper.readTree(codec.encode(envelope)).get("payload").isObject()).isTrue();
    }
}

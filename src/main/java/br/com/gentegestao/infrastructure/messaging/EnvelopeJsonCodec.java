package br.com.gentegestao.infrastructure.messaging;

import br.com.gentegestao.application.event.EventEnvelope;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.UUID;

/** Converte o envelope de evento de/para o JSON publicado no Kafka (spec §6.2). */
@Component
public class EnvelopeJsonCodec {

    private final JsonMapper jsonMapper;

    /** @param jsonMapper serializador JSON */
    public EnvelopeJsonCodec(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /**
     * @param envelope evento
     * @return JSON com o payload embutido como objeto
     */
    public String encode(EventEnvelope envelope) {
        ObjectNode node = jsonMapper.createObjectNode();
        node.put("eventId", envelope.eventId().toString());
        node.put("eventType", envelope.eventType());
        node.put("eventVersion", envelope.eventVersion());
        node.put("occurredAt", envelope.occurredAt().toString());
        node.put("aggregateId", envelope.aggregateId().toString());
        node.set("payload", jsonMapper.readTree(envelope.payload()));
        return jsonMapper.writeValueAsString(node);
    }

    /**
     * @param json mensagem recebida
     * @return envelope
     */
    public EventEnvelope decode(String json) {
        JsonNode node = jsonMapper.readTree(json);
        return new EventEnvelope(
                UUID.fromString(node.required("eventId").asString()),
                node.required("eventType").asString(),
                node.required("eventVersion").asInt(),
                Instant.parse(node.required("occurredAt").asString()),
                UUID.fromString(node.required("aggregateId").asString()),
                jsonMapper.writeValueAsString(node.required("payload")));
    }
}

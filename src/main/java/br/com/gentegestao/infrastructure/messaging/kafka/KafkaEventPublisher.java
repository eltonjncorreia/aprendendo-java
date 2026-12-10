package br.com.gentegestao.infrastructure.messaging.kafka;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.EventPublicationException;
import br.com.gentegestao.application.port.out.EventPublisher;
import br.com.gentegestao.infrastructure.messaging.EnvelopeJsonCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Publica eventos no Kafka com chave {@code aggregateId} (ordem garantida por colaborador)
 * e espera a confirmação do broker antes de o relay marcar o evento como publicado.
 */
@Component
@ConditionalOnProperty(name = "app.messaging.type", havingValue = "kafka")
public class KafkaEventPublisher implements EventPublisher {

    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final KafkaTemplate<String, String> kafka;
    private final EnvelopeJsonCodec codec;
    private final String topic;

    /**
     * @param kafka template do Kafka
     * @param codec conversor do envelope
     * @param topic tópico dos eventos de colaborador
     */
    public KafkaEventPublisher(KafkaTemplate<String, String> kafka, EnvelopeJsonCodec codec,
                               @Value("${app.messaging.topic}") String topic) {
        this.kafka = kafka;
        this.codec = codec;
        this.topic = topic;
    }

    @Override
    public void publish(EventEnvelope envelope) {
        try {
            kafka.send(topic, envelope.aggregateId().toString(), codec.encode(envelope))
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new EventPublicationException("Publicação interrompida", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new EventPublicationException("Kafka não confirmou a publicação", e);
        }
    }
}

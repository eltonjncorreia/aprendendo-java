package br.com.gentegestao.application.port.out;

import br.com.gentegestao.application.event.EventEnvelope;

/** Port de publicação de eventos no meio de transporte (Kafka em {@code prod}, Spring Events em {@code local}). */
public interface EventPublisher {

    /**
     * Publica o evento e só retorna depois da confirmação do transporte.
     *
     * @param envelope evento a publicar
     * @throws EventPublicationException se o transporte não confirmar a publicação
     */
    void publish(EventEnvelope envelope);
}

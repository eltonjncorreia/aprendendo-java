package br.com.gentegestao.application.port.out;

/** Falha ao publicar um evento no transporte. O evento continua pendente no outbox. */
public class EventPublicationException extends RuntimeException {

    /**
     * @param message descrição da falha
     * @param cause   causa original
     */
    public EventPublicationException(String message, Throwable cause) {
        super(message, cause);
    }
}

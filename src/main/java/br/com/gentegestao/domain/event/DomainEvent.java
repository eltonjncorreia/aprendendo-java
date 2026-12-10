package br.com.gentegestao.domain.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Evento de domínio: algo que aconteceu e que outros contextos podem querer saber.
 *
 * <p>O payload carrega apenas identificadores e status, nunca dados pessoais (spec §6.3, LGPD).
 */
public interface DomainEvent {

    /** @return identificador único do evento, usado para idempotência nos consumidores */
    UUID eventId();

    /** @return instante em que o fato ocorreu */
    Instant occurredAt();

    /** @return id do aggregate que originou o evento (também é a chave de particionamento) */
    UUID aggregateId();

    /** @return versão do contrato do evento */
    int eventVersion();

    /** @return campos do contrato do evento, na ordem definida pela spec */
    Map<String, Object> payload();

    /** @return nome do tipo do evento, igual ao nome da classe */
    default String eventType() {
        return getClass().getSimpleName();
    }
}

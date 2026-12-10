package br.com.gentegestao.application.port.out;

import br.com.gentegestao.application.event.EventEnvelope;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Port de leitura e atualização dos eventos pendentes do outbox, usado pelo relay. */
public interface OutboxRepository {

    /**
     * Busca eventos ainda não publicados, na ordem em que foram gravados.
     * A implementação deve bloquear as linhas lidas para que dois relays não publiquem o mesmo lote.
     *
     * @param limit tamanho máximo do lote
     * @return eventos pendentes em ordem
     */
    List<EventEnvelope> findPending(int limit);

    /**
     * Marca um evento como publicado.
     *
     * @param eventId     evento
     * @param publishedAt instante da publicação
     */
    void markPublished(UUID eventId, Instant publishedAt);

    /**
     * Registra uma tentativa de publicação que falhou.
     *
     * @param eventId evento
     */
    void markFailed(UUID eventId);
}

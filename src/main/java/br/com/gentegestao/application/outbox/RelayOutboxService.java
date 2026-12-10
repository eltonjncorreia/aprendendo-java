package br.com.gentegestao.application.outbox;

import br.com.gentegestao.application.event.EventEnvelope;
import br.com.gentegestao.application.port.out.EventPublisher;
import br.com.gentegestao.application.port.out.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * Relay do Transactional Outbox (ADR 0002): lê eventos pendentes, publica e marca como publicados.
 *
 * <p>Processa em ordem e para no primeiro erro, para não publicar um evento posterior antes de um anterior
 * do mesmo colaborador. O evento que falhou fica pendente e é tentado de novo na próxima rodada.
 * A transação é aberta por quem chama (infraestrutura).
 */
public final class RelayOutboxService {

    private static final Logger LOG = LoggerFactory.getLogger(RelayOutboxService.class);

    private final OutboxRepository outbox;
    private final EventPublisher publisher;
    private final Clock clock;

    /**
     * @param outbox    port do outbox
     * @param publisher port de publicação
     * @param clock     relógio para o instante de publicação
     */
    public RelayOutboxService(OutboxRepository outbox, EventPublisher publisher, Clock clock) {
        this.outbox = Objects.requireNonNull(outbox, "outbox");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Executa uma rodada do relay.
     *
     * @param batchSize máximo de eventos por rodada
     * @return quantos eventos foram lidos e publicados
     */
    public RelayResult relayPendingEvents(int batchSize) {
        if (batchSize < 1) {
            throw new IllegalArgumentException("batchSize deve ser >= 1");
        }
        List<EventEnvelope> pending = outbox.findPending(batchSize);
        int published = 0;
        for (EventEnvelope envelope : pending) {
            try {
                publisher.publish(envelope);
            } catch (RuntimeException e) {
                outbox.markFailed(envelope.eventId());
                LOG.atWarn()
                        .addKeyValue("eventId", envelope.eventId())
                        .addKeyValue("eventType", envelope.eventType())
                        .setCause(e)
                        .log("Falha ao publicar evento do outbox; nova tentativa na próxima rodada");
                return new RelayResult(pending.size(), published, true);
            }
            outbox.markPublished(envelope.eventId(), clock.instant());
            published++;
        }
        return new RelayResult(pending.size(), published, false);
    }
}

package br.com.gentegestao.infrastructure.outbox;

import br.com.gentegestao.application.outbox.RelayOutboxService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Executa o relay do outbox periodicamente, cada rodada em uma transação
 * (necessária para o {@code FOR UPDATE SKIP LOCKED}). Também expõe a métrica {@code outbox.pending}.
 */
@Component
@ConditionalOnProperty(name = "app.outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelayScheduler {

    private final RelayOutboxService relay;
    private final TransactionTemplate transaction;
    private final OutboxProperties properties;

    /**
     * @param relay       serviço de relay
     * @param transaction template de transação
     * @param properties  configuração do outbox
     * @param repository  repositório do outbox (para a métrica)
     * @param meters      registro de métricas
     */
    public OutboxRelayScheduler(RelayOutboxService relay, TransactionTemplate transaction,
                                OutboxProperties properties, JdbcOutboxRepository repository,
                                MeterRegistry meters) {
        this.relay = relay;
        this.transaction = transaction;
        this.properties = properties;
        Gauge.builder("outbox.pending", repository, JdbcOutboxRepository::countPending)
                .description("Eventos ainda não publicados no outbox")
                .register(meters);
    }

    /** Uma rodada do relay. O intervalo vem de {@code app.outbox.relay.interval-ms}. */
    @Scheduled(fixedDelayString = "${app.outbox.relay.interval-ms:1000}")
    public void relay() {
        transaction.executeWithoutResult(status -> relay.relayPendingEvents(properties.batchSize()));
    }
}

package br.com.gentegestao.infrastructure.outbox;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do outbox ({@code app.outbox.*}).
 *
 * @param batchSize  máximo de eventos por rodada do relay
 * @param skipLocked usa {@code FOR UPDATE SKIP LOCKED} (PostgreSQL); desligado no H2
 */
@ConfigurationProperties("app.outbox")
public record OutboxProperties(int batchSize, boolean skipLocked) {

    /** Aplica valores padrão quando a propriedade não é informada. */
    public OutboxProperties {
        if (batchSize <= 0) {
            batchSize = 100;
        }
    }
}

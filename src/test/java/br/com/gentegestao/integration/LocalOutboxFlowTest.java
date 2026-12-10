package br.com.gentegestao.integration;

import br.com.gentegestao.application.port.out.DomainEventOutbox;
import br.com.gentegestao.domain.employee.EmployeeCreatedEvent;
import br.com.gentegestao.domain.employee.EmployeeStatus;
import br.com.gentegestao.domain.employee.EmployeeStatusChangedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/** Fluxo completo do outbox no perfil local (H2 + Spring Events), sem Docker. */
@SpringBootTest(properties = "app.outbox.relay.interval-ms=100")
@ActiveProfiles("local")
class LocalOutboxFlowTest {

    @Autowired
    DomainEventOutbox outbox;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    JdbcClient jdbc;

    private final Clock clock = Clock.systemUTC();

    @Test
    void eventoConfirmadoEPublicadoEGravadoNoHistorico() {
        UUID employeeId = UUID.randomUUID();
        var created = EmployeeCreatedEvent.of(employeeId, UUID.randomUUID(), UUID.randomUUID(), clock);
        var deactivated = EmployeeStatusChangedEvent.of(employeeId, EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE,
                clock);

        transaction.executeWithoutResult(status -> outbox.append(List.of(created, deactivated)));

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(historyCount(created.eventId())).isEqualTo(1);
            assertThat(historyCount(deactivated.eventId())).isEqualTo(1);
            assertThat(pendingCount(created.eventId())).isZero();
        });
    }

    @Test
    void rollbackDaTransacaoNaoGeraEvento() {
        var event = EmployeeCreatedEvent.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);

        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            outbox.append(List.of(event));
            throw new IllegalStateException("falha no cadastro");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(jdbc.sql("SELECT COUNT(*) FROM outbox_events WHERE id = :id")
                .param("id", event.eventId()).query(Long.class).single()).isZero();
    }

    @Test
    void gravarNoOutboxForaDeTransacaoEProibido() {
        var event = EmployeeCreatedEvent.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), clock);

        assertThatThrownBy(() -> outbox.append(List.of(event)))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    private long historyCount(UUID eventId) {
        return jdbc.sql("SELECT COUNT(*) FROM employee_events WHERE event_id = :id")
                .param("id", eventId).query(Long.class).single();
    }

    private long pendingCount(UUID eventId) {
        return jdbc.sql("SELECT COUNT(*) FROM outbox_events WHERE id = :id AND published_at IS NULL")
                .param("id", eventId).query(Long.class).single();
    }
}

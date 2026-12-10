package br.com.gentegestao.domain.employee;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeEventsTest {

    private static final Instant NOW = Instant.parse("2026-12-10T13:00:00Z");
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final UUID employeeId = UUID.randomUUID();
    private final UUID departmentId = UUID.randomUUID();
    private final UUID positionId = UUID.randomUUID();

    @Test
    void eventoDeCadastroNasceAtivoComContratoDaSpec() {
        EmployeeCreatedEvent event = EmployeeCreatedEvent.of(employeeId, departmentId, positionId, clock);

        assertThat(event.eventId()).isNotNull();
        assertThat(event.occurredAt()).isEqualTo(NOW);
        assertThat(event.aggregateId()).isEqualTo(employeeId);
        assertThat(event.eventType()).isEqualTo("EmployeeCreatedEvent");
        assertThat(event.eventVersion()).isEqualTo(1);
        assertThat(event.payload()).containsExactly(
                org.assertj.core.api.Assertions.entry("employeeId", employeeId.toString()),
                org.assertj.core.api.Assertions.entry("departmentId", departmentId.toString()),
                org.assertj.core.api.Assertions.entry("positionId", positionId.toString()),
                org.assertj.core.api.Assertions.entry("status", "ACTIVE"));
    }

    @Test
    void eventosDiferentesTemIdsDiferentes() {
        assertThat(EmployeeCreatedEvent.of(employeeId, departmentId, positionId, clock).eventId())
                .isNotEqualTo(EmployeeCreatedEvent.of(employeeId, departmentId, positionId, clock).eventId());
    }

    @Test
    void eventoDeCadastroNaoAceitaCampoNulo() {
        assertThatThrownBy(() -> EmployeeCreatedEvent.of(null, departmentId, positionId, clock))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("employeeId");
    }

    @Test
    void eventoDeMudancaDeStatusTemContratoDaSpec() {
        EmployeeStatusChangedEvent event = EmployeeStatusChangedEvent.of(
                employeeId, EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE, clock);

        assertThat(event.aggregateId()).isEqualTo(employeeId);
        assertThat(event.occurredAt()).isEqualTo(NOW);
        assertThat(event.eventType()).isEqualTo("EmployeeStatusChangedEvent");
        assertThat(event.eventVersion()).isEqualTo(1);
        assertThat(event.payload()).containsExactly(
                org.assertj.core.api.Assertions.entry("employeeId", employeeId.toString()),
                org.assertj.core.api.Assertions.entry("previousStatus", "ACTIVE"),
                org.assertj.core.api.Assertions.entry("newStatus", "INACTIVE"));
    }

    @Test
    void eventoDeMudancaDeStatusExigeMudancaReal() {
        assertThatThrownBy(() -> EmployeeStatusChangedEvent.of(
                employeeId, EmployeeStatus.INACTIVE, EmployeeStatus.INACTIVE, clock))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void payloadNaoCarregaDadosPessoais() {
        assertThat(EmployeeCreatedEvent.of(employeeId, departmentId, positionId, clock).payload())
                .doesNotContainKeys("name", "email");
        assertThat(EmployeeStatusChangedEvent.of(employeeId, EmployeeStatus.ACTIVE, EmployeeStatus.INACTIVE, clock)
                .payload()).doesNotContainKeys("name", "email");
    }
}

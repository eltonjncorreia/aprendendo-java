package br.com.gentegestao.infrastructure.config;

import br.com.gentegestao.application.event.EmployeeEventAuditHandler;
import br.com.gentegestao.application.event.EmployeeEventLogHandler;
import br.com.gentegestao.application.outbox.RelayOutboxService;
import br.com.gentegestao.application.port.out.EmployeeEventHistory;
import br.com.gentegestao.application.port.out.EventPublisher;
import br.com.gentegestao.application.port.out.OutboxRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Monta os serviços da camada de aplicação como beans. A camada de aplicação não conhece Spring
 * (ADR 0001); a ligação acontece aqui.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableAsync
public class ApplicationConfig {

    /** @return relógio do sistema em UTC */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * @param outbox    adapter do outbox
     * @param publisher adapter de publicação do perfil ativo
     * @param clock     relógio
     * @return relay do outbox
     */
    @Bean
    RelayOutboxService relayOutboxService(OutboxRepository outbox, EventPublisher publisher, Clock clock) {
        return new RelayOutboxService(outbox, publisher, clock);
    }

    /**
     * @param history adapter do histórico
     * @param clock   relógio
     * @return consumidor que grava {@code employee_events}
     */
    @Bean
    EmployeeEventAuditHandler employeeEventAuditHandler(EmployeeEventHistory history, Clock clock) {
        return new EmployeeEventAuditHandler(history, clock);
    }

    /** @return consumidor que gera log estruturado */
    @Bean
    EmployeeEventLogHandler employeeEventLogHandler() {
        return new EmployeeEventLogHandler();
    }
}

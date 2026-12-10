package br.com.gentegestao.application.port.out;

import br.com.gentegestao.application.event.EventEnvelope;

import java.time.Instant;

/** Port do histórico de eventos consumidos ({@code employee_events}). */
public interface EmployeeEventHistory {

    /**
     * Grava o evento se ainda não existir um registro com o mesmo {@code eventId}.
     *
     * @param envelope   evento consumido
     * @param consumedAt instante do consumo
     * @return {@code true} se gravou, {@code false} se o evento já estava no histórico
     */
    boolean recordIfAbsent(EventEnvelope envelope, Instant consumedAt);
}

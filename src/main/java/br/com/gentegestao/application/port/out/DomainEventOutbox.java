package br.com.gentegestao.application.port.out;

import br.com.gentegestao.domain.event.DomainEvent;

import java.util.List;

/**
 * Port de saída do Transactional Outbox (ADR 0002).
 *
 * <p>Deve ser chamado dentro da mesma transação que grava o aggregate: assim o evento existe
 * se, e somente se, a mudança de negócio foi confirmada. Nunca publica no broker diretamente.
 */
public interface DomainEventOutbox {

    /**
     * Registra eventos pendentes de publicação.
     *
     * @param events eventos de domínio na ordem em que ocorreram
     */
    void append(List<? extends DomainEvent> events);
}

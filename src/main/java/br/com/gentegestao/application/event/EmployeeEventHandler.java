package br.com.gentegestao.application.event;

/**
 * Consumidor interno de eventos de colaborador. Novos consumidores implementam esta interface
 * sem alterar o código de cadastro (critério de sucesso do PRD).
 *
 * <p>A entrega é pelo menos uma vez: implementações precisam tolerar o mesmo evento repetido.
 */
public interface EmployeeEventHandler {

    /**
     * Processa um evento.
     *
     * @param envelope evento recebido
     */
    void handle(EventEnvelope envelope);
}

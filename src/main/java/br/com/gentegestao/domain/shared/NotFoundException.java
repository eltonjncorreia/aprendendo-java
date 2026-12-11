package br.com.gentegestao.domain.shared;

/** Recurso pedido não existe (HTTP 404). Cada contexto cria a sua subclasse. */
public abstract class NotFoundException extends RuntimeException {

    /** @param message descrição, sem dados pessoais */
    protected NotFoundException(String message) {
        super(message);
    }
}

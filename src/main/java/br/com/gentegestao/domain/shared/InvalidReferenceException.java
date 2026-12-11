package br.com.gentegestao.domain.shared;

/** Requisição referencia outro recurso que não existe (HTTP 422). */
public abstract class InvalidReferenceException extends RuntimeException {

    /** @param message descrição, sem dados pessoais */
    protected InvalidReferenceException(String message) {
        super(message);
    }
}

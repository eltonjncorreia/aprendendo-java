package br.com.gentegestao.domain.shared;

/** Operação conflita com o estado atual, por exemplo duplicidade (HTTP 409). */
public abstract class ConflictException extends RuntimeException {

    /** @param message descrição, sem dados pessoais */
    protected ConflictException(String message) {
        super(message);
    }
}

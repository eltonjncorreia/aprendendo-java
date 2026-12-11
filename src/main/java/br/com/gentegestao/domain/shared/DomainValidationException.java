package br.com.gentegestao.domain.shared;

/** Dado que viola uma regra de formato ou invariante do domínio (HTTP 400). */
public class DomainValidationException extends RuntimeException {

    private final String field;

    /**
     * @param field   campo inválido
     * @param message motivo, sem ecoar o valor recebido
     */
    public DomainValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** @return campo inválido */
    public String field() {
        return field;
    }
}

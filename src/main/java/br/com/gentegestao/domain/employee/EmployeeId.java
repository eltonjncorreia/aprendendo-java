package br.com.gentegestao.domain.employee;

import java.util.Objects;
import java.util.UUID;

/**
 * Identificador de colaborador.
 *
 * @param value UUID do identificador
 */
public record EmployeeId(UUID value) {

    /** Garante que o identificador não é nulo. */
    public EmployeeId {
        Objects.requireNonNull(value, "value");
    }

    /** @return novo identificador aleatório */
    public static EmployeeId newId() {
        return new EmployeeId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}

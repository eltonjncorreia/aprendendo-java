package br.com.gentegestao.domain.department;

import java.util.Objects;
import java.util.UUID;

/**
 * Identificador de departamento.
 *
 * @param value UUID do identificador
 */
public record DepartmentId(UUID value) {

    /** Garante que o identificador não é nulo. */
    public DepartmentId {
        Objects.requireNonNull(value, "value");
    }

    /** @return novo identificador aleatório */
    public static DepartmentId newId() {
        return new DepartmentId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}

package br.com.gentegestao.domain.position;

import java.util.Objects;
import java.util.UUID;

/**
 * Identificador de cargo.
 *
 * @param value UUID do identificador
 */
public record PositionId(UUID value) {

    /** Garante que o identificador não é nulo. */
    public PositionId {
        Objects.requireNonNull(value, "value");
    }

    /** @return novo identificador aleatório */
    public static PositionId newId() {
        return new PositionId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}

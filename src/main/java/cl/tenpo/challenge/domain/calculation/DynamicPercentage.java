package cl.tenpo.challenge.domain.calculation;

import java.math.BigDecimal;

/**
 * Value Object — porcentaje dinámico obtenido del servicio externo.
 * Encapsula el valor y provee el factor de multiplicación (ej: 10% → 1.10).
 *
 * @param value porcentaje como número decimal (ej: 10.00 representa el 10%)
 */
public record DynamicPercentage(BigDecimal value) {

    public DynamicPercentage {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El porcentaje no puede ser nulo ni negativo");
        }
    }

    /**
     * Aplica el porcentaje a la suma y retorna el resultado final.
     * Fórmula: sum + (sum * value / 100)
     * Ejemplo: applyTo(10) con value=10 → 10 + 1 = 11
     */
    public BigDecimal applyTo(BigDecimal sum) {
        BigDecimal increment = sum.multiply(value)
                .divide(BigDecimal.valueOf(100));
        return sum.add(increment);
    }
}

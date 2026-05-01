package cl.tenpo.challenge.domain.calculation;

import java.math.BigDecimal;

/**
 * Value Object — resultado del cálculo (num1 + num2) + porcentaje dinámico.
 * Inmutable por ser record de Java 21. El dominio no depende de ningún framework.
 *
 * @param num1       primer operando recibido
 * @param num2       segundo operando recibido
 * @param percentage porcentaje aplicado (ej: 10.00)
 * @param result     resultado final (ej: 11.00 para num1=5, num2=5, pct=10%)
 */
public record CalculationResult(
        BigDecimal num1,
        BigDecimal num2,
        BigDecimal percentage,
        BigDecimal result
) {
    /**
     * Validaciones de dominio: no se permiten nulos ni porcentaje negativo.
     */
    public CalculationResult {
        if (num1 == null || num2 == null) {
            throw new IllegalArgumentException("Los operandos num1 y num2 no pueden ser nulos");
        }
        if (percentage == null || percentage.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El porcentaje no puede ser nulo ni negativo");
        }
        if (result == null) {
            throw new IllegalArgumentException("El resultado no puede ser nulo");
        }
    }
}

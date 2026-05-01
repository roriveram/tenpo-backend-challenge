package cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * DTO de request para el endpoint de cálculo (CH-F1).
 * Record de Java 21 — inmutable. Las anotaciones @Valid se procesan en el controller.
 */
@Schema(description = "Parámetros para el cálculo con porcentaje dinámico")
public record CalculationRequest(

        @Schema(description = "Primer operando", example = "5.00")
        @NotNull(message = "num1 es obligatorio")
        @DecimalMin(value = "0.00", message = "num1 debe ser mayor o igual a 0")
        BigDecimal num1,

        @Schema(description = "Segundo operando", example = "5.00")
        @NotNull(message = "num2 es obligatorio")
        @DecimalMin(value = "0.00", message = "num2 debe ser mayor o igual a 0")
        BigDecimal num2
) {
}

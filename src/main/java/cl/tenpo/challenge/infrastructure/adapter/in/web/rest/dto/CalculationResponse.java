package cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto;

import cl.tenpo.challenge.domain.calculation.CalculationResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * DTO de respuesta para el endpoint de cálculo (CH-F1).
 * Incluye los operandos, porcentaje aplicado y resultado final para transparencia.
 */
@Schema(description = "Resultado del cálculo con porcentaje dinámico")
public record CalculationResponse(

        @Schema(description = "Primer operando recibido", example = "5.00")
        BigDecimal num1,

        @Schema(description = "Segundo operando recibido", example = "5.00")
        BigDecimal num2,

        @Schema(description = "Porcentaje dinámico aplicado", example = "10.00")
        BigDecimal percentage,

        @Schema(description = "Resultado final: (num1 + num2) + porcentaje aplicado", example = "11.00")
        BigDecimal result
) {
    /** Factory method — convierte el VO de dominio al DTO de respuesta. */
    public static CalculationResponse from(CalculationResult result) {
        return new CalculationResponse(
                result.num1(),
                result.num2(),
                result.percentage(),
                result.result()
        );
    }
}

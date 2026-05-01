package cl.tenpo.challenge.domain.calculation.port.in;

import cl.tenpo.challenge.domain.calculation.CalculationResult;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

/**
 * Puerto de entrada — caso de uso de cálculo (CH-F1).
 * Define el contrato que los controladores REST invocan.
 * Implementado por CalculateService en la capa de aplicación.
 */
public interface CalculateUseCase {

    /**
     * Suma num1 + num2 y aplica el porcentaje dinámico obtenido del servicio externo.
     *
     * @param num1 primer operando
     * @param num2 segundo operando
     * @return Mono con el resultado del cálculo
     */
    Mono<CalculationResult> calculate(BigDecimal num1, BigDecimal num2);
}

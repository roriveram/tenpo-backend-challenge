package cl.tenpo.challenge.infrastructure.adapter.out.client.percentage;

import java.math.BigDecimal;

/**
 * DTO de respuesta del servicio externo de porcentaje.
 * Representa el JSON: {"value": 10}
 * Record de Java 21 — inmutable y sin boilerplate.
 */
public record PercentageResponse(BigDecimal value) {
}

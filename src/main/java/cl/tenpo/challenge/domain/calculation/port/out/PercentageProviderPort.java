package cl.tenpo.challenge.domain.calculation.port.out;

import cl.tenpo.challenge.domain.calculation.DynamicPercentage;
import reactor.core.publisher.Mono;

/**
 * Puerto de salida — proveedor del porcentaje dinámico (CH-F1, CH-F2).
 * El dominio define esta interfaz; la infraestructura la implementa
 * con un WebClient que llama al servicio externo (WireMock).
 * Incluye la lógica de reintentos y circuit breaker en el adaptador.
 */
public interface PercentageProviderPort {

    /**
     * Obtiene el porcentaje dinámico del servicio externo.
     * El adaptador aplica Resilience4j (Retry 3 veces + Circuit Breaker).
     *
     * @return Mono con el porcentaje, o error si el servicio no está disponible
     */
    Mono<DynamicPercentage> getPercentage();
}

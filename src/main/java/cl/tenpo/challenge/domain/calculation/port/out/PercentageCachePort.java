package cl.tenpo.challenge.domain.calculation.port.out;

import cl.tenpo.challenge.domain.calculation.DynamicPercentage;

import java.util.Optional;

/**
 * Puerto de salida — caché del último porcentaje conocido (CONSULTA-05).
 * Permite degradación elegante: si el servicio externo cae, retornamos
 * el último valor cacheado en lugar de fallar completamente (OL-7).
 * Implementado con Caffeine en la capa de infraestructura.
 */
public interface PercentageCachePort {

    /**
     * Retorna el último porcentaje cacheado, si existe y no expiró (TTL 30 min).
     */
    Optional<DynamicPercentage> getLastKnown();

    /**
     * Almacena el porcentaje obtenido exitosamente del servicio externo.
     */
    void cache(DynamicPercentage percentage);
}

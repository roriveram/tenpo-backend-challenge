package cl.tenpo.challenge.application.calculation;

import cl.tenpo.challenge.domain.calculation.CalculationResult;
import cl.tenpo.challenge.domain.calculation.DynamicPercentage;
import cl.tenpo.challenge.domain.calculation.port.in.CalculateUseCase;
import cl.tenpo.challenge.domain.calculation.port.out.PercentageCachePort;
import cl.tenpo.challenge.domain.calculation.port.out.PercentageProviderPort;
import cl.tenpo.challenge.domain.shared.exception.ExternalServiceUnavailableException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Servicio de aplicación — implementa el caso de uso de cálculo (CH-F1).
 * Orquesta: obtener porcentaje → cachear → calcular resultado.
 * Si el proveedor falla, usa el último porcentaje cacheado (fallback, OL-7).
 */
@Service
public class CalculateService implements CalculateUseCase {

    private final PercentageProviderPort percentageProvider;
    private final PercentageCachePort percentageCache;

    public CalculateService(PercentageProviderPort percentageProvider,
                            PercentageCachePort percentageCache) {
        this.percentageProvider = percentageProvider;
        this.percentageCache = percentageCache;
    }

    @Override
    public Mono<CalculationResult> calculate(BigDecimal num1, BigDecimal num2) {
        return percentageProvider.getPercentage()
                // Si el proveedor externo responde OK, lo almacenamos en caché
                .doOnNext(percentageCache::cache)
                // Si el proveedor falla, intentamos con el valor cacheado
                .onErrorResume(ex -> resolveFromCache(ex))
                .map(percentage -> buildResult(num1, num2, percentage));
    }

    /**
     * Fallback: usa el último porcentaje conocido de la caché de Caffeine.
     * Si no hay valor cacheado, propaga una excepción clara hacia el cliente.
     */
    private Mono<DynamicPercentage> resolveFromCache(Throwable originalError) {
        return percentageCache.getLastKnown()
                .map(Mono::just)
                .orElseGet(() -> Mono.error(new ExternalServiceUnavailableException(
                        "El servicio de porcentaje no está disponible y no hay valor en caché",
                        originalError)));
    }

    /**
     * Aplica la fórmula de negocio: result = (num1 + num2) + ((num1 + num2) * percentage / 100)
     * Se redondea a 2 decimales con HALF_UP (estándar financiero).
     */
    private CalculationResult buildResult(BigDecimal num1, BigDecimal num2,
                                          DynamicPercentage percentage) {
        BigDecimal sum = num1.add(num2);
        BigDecimal result = percentage.applyTo(sum)
                .setScale(2, RoundingMode.HALF_UP);
        return new CalculationResult(num1, num2, percentage.value(), result);
    }
}

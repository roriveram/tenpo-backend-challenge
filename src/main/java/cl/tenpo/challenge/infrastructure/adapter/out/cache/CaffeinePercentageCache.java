package cl.tenpo.challenge.infrastructure.adapter.out.cache;

import cl.tenpo.challenge.domain.calculation.DynamicPercentage;
import cl.tenpo.challenge.domain.calculation.port.out.PercentageCachePort;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Adaptador de salida — caché en memoria con Caffeine (CONSULTA-05, OL-7).
 * Almacena el último porcentaje obtenido exitosamente del servicio externo.
 * TTL de 30 minutos: si el servicio externo cae, podemos responder con el
 * valor anterior hasta 30 minutos sin errores (degradación elegante).
 *
 * La clave "LAST" es una constante porque sólo guardamos un valor de porcentaje.
 * Si el challenge requiriera múltiples porcentajes (por tipo, por usuario),
 * la clave sería dinámica.
 */
@Component
public class CaffeinePercentageCache implements PercentageCachePort {

    private static final Logger log = LoggerFactory.getLogger(CaffeinePercentageCache.class);
    private static final String CACHE_KEY = "LAST";

    private final Cache<String, DynamicPercentage> cache;

    public CaffeinePercentageCache(
            @Value("${app.percentage-cache.ttl-minutes:30}") long ttlMinutes,
            @Value("${app.percentage-cache.max-size:10}") long maxSize) {
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(ttlMinutes))
                .maximumSize(maxSize)
                .build();
        log.info("Caché de porcentaje inicializada: TTL={}min, maxSize={}", ttlMinutes, maxSize);
    }

    @Override
    public Optional<DynamicPercentage> getLastKnown() {
        DynamicPercentage cached = cache.getIfPresent(CACHE_KEY);
        if (cached != null) {
            log.debug("Cache HIT — usando porcentaje cacheado: {}%", cached.value());
        }
        return Optional.ofNullable(cached);
    }

    @Override
    public void cache(DynamicPercentage percentage) {
        cache.put(CACHE_KEY, percentage);
        log.debug("Porcentaje almacenado en caché: {}%", percentage.value());
    }
}

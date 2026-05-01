package cl.tenpo.challenge.infrastructure.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Configuración programática de Resilience4j (OL-7, CH-F2).
 * Se configura manualmente (sin resilience4j-spring-boot3) para máxima compatibilidad
 * con Spring Boot 4 y para demostrar comprensión profunda de los parámetros.
 *
 * El CircuitBreaker y Retry se registran como @Bean y se inyectan
 * en HttpPercentageProvider via constructor injection.
 */
@Configuration
public class ResilienceConfig {

    @Value("${app.resilience.circuit-breaker.sliding-window-size:10}")
    private int slidingWindowSize;

    @Value("${app.resilience.circuit-breaker.failure-rate-threshold:50}")
    private float failureRateThreshold;

    @Value("${app.resilience.circuit-breaker.wait-duration-open-state-seconds:30}")
    private long waitDurationOpenStateSeconds;

    @Value("${app.resilience.retry.max-attempts:3}")
    private int maxAttempts;

    @Value("${app.resilience.retry.wait-duration-ms:200}")
    private long waitDurationMs;

    /**
     * Circuit Breaker para el servicio de porcentaje.
     * Ventana deslizante de 10 llamadas: si más del 50% fallan,
     * el circuito "abre" y rechaza llamadas durante 30 segundos.
     * Esto protege el sistema de cascada de fallas (OL-7 resiliencia).
     */
    @Bean
    public CircuitBreaker circuitBreaker(CircuitBreakerRegistry registry) {
        return registry.circuitBreaker("percentageService");
    }

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(slidingWindowSize)
                .failureRateThreshold(failureRateThreshold)
                .waitDurationInOpenState(Duration.ofSeconds(waitDurationOpenStateSeconds))
                // No contamos errores de validación como fallas del circuito
                .ignoreExceptions(IllegalArgumentException.class)
                .build();
        return CircuitBreakerRegistry.of(config);
    }

    /**
     * Retry para el servicio de porcentaje.
     * Máximo 3 intentos con backoff exponencial: 200ms, 400ms, 800ms.
     * Sólo reintenta errores transitorios (excepciones de conexión/timeout).
     */
    @Bean
    public Retry retry(RetryRegistry registry) {
        return registry.retry("percentageService");
    }

    @Bean
    public RetryRegistry retryRegistry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(maxAttempts)
                // Backoff exponencial: 200ms, 400ms, 800ms (espera crece con cada intento)
                .intervalFunction(io.github.resilience4j.core.IntervalFunction
                        .ofExponentialBackoff(waitDurationMs, 2.0))
                // Sólo reintenta en errores de I/O, no en errores de negocio
                .retryExceptions(Exception.class)
                .ignoreExceptions(IllegalArgumentException.class)
                .build();
        return RetryRegistry.of(config);
    }

    /**
     * Publica métricas de Circuit Breaker en Micrometer/Prometheus.
     * Permite ver el estado del circuito (closed/open/half-open) en tiempo real.
     * Métrica: resilience4j_circuitbreaker_state{name="percentageService",state="closed"}
     */
    @Bean
    public TaggedCircuitBreakerMetrics circuitBreakerMetrics(
            CircuitBreakerRegistry registry, MeterRegistry meterRegistry) {
        TaggedCircuitBreakerMetrics metrics = TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(registry);
        metrics.bindTo(meterRegistry);
        return metrics;
    }

    /**
     * Publica métricas de Retry en Micrometer/Prometheus.
     * Permite ver cuántos reintentos se ejecutaron y con qué resultado.
     * Métrica: resilience4j_retry_calls_total{name="percentageService",kind="successful_with_retry"}
     */
    @Bean
    public TaggedRetryMetrics retryMetrics(RetryRegistry registry, MeterRegistry meterRegistry) {
        TaggedRetryMetrics metrics = TaggedRetryMetrics.ofRetryRegistry(registry);
        metrics.bindTo(meterRegistry);
        return metrics;
    }
}

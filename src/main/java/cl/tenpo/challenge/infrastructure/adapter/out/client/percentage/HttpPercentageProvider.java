package cl.tenpo.challenge.infrastructure.adapter.out.client.percentage;

import cl.tenpo.challenge.domain.calculation.DynamicPercentage;
import cl.tenpo.challenge.domain.calculation.port.out.PercentageProviderPort;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.retry.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Adaptador de salida — obtiene el porcentaje dinámico del servicio externo (CH-F1, CH-F2).
 * Implementa resiliencia con Resilience4j usando el patrón operator reactivo:
 *   1. Timeout: 2 segundos por intento
 *   2. Retry: máximo 3 intentos con backoff exponencial
 *   3. Circuit Breaker: abre tras el 50% de fallos en ventana de 10 calls
 *
 * Los operadores se aplican en orden inverso al de lectura:
 *   webClient → timeout → CB → Retry (el retry envuelve todo lo anterior)
 */
@Component
public class HttpPercentageProvider implements PercentageProviderPort {

    private static final Logger log = LoggerFactory.getLogger(HttpPercentageProvider.class);

    private final WebClient webClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public HttpPercentageProvider(
            @Qualifier("percentageWebClient") WebClient webClient,
            CircuitBreaker circuitBreaker,
            Retry retry) {
        this.webClient = webClient;
        this.circuitBreaker = circuitBreaker;
        this.retry = retry;
    }

    @Override
    public Mono<DynamicPercentage> getPercentage() {
        return webClient.get()
                .uri("/percentage")
                .retrieve()
                .bodyToMono(PercentageResponse.class)
                // Timeout por intento (antes del retry): 2 segundos
                .timeout(Duration.ofSeconds(2))
                .map(resp -> new DynamicPercentage(resp.value()))
                .doOnNext(p -> log.debug("Porcentaje obtenido del servicio externo: {}%", p.value()))
                .doOnError(e -> log.warn("Error al obtener porcentaje del servicio externo: {}", e.getMessage()))
                // Circuit Breaker: envuelve la operación — si el circuito está abierto, falla rápido
                .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                // Retry: reintenta hasta 3 veces con backoff exponencial si hay error
                .transformDeferred(RetryOperator.of(retry));
    }
}

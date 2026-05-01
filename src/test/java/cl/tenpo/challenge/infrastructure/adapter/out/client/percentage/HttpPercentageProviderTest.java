package cl.tenpo.challenge.infrastructure.adapter.out.client.percentage;

import cl.tenpo.challenge.domain.calculation.DynamicPercentage;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test unitario del adaptador HTTP con Exchange Function mock.
 *
 * WireMock 3.9.1 requiere Jetty 11, incompatible con Spring Boot 4 que gestiona
 * Jetty 12. Como alternativa se usa WebClient.builder().exchangeFunction() para
 * interceptar las llamadas HTTP sin necesitar un servidor real.
 *
 * Los valores de Resilience4j se configuran directamente (sin ResilienceConfig)
 * para evitar el problema de @Value sin contexto Spring en tests puros.
 */
@DisplayName("HttpPercentageProvider — resiliencia con cliente HTTP mockeado")
class HttpPercentageProviderTest {

    /**
     * Construye un proveedor con WebClient mockeado y Resilience4j configurado explícitamente.
     * Se usa waitDuration corto (10ms) para que los reintentos no ralenticen los tests.
     */
    private HttpPercentageProvider buildProvider(ExchangeFunction exchangeFn) {
        CircuitBreakerConfig cbConfig = CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .failureRateThreshold(50)
                .build();
        CircuitBreaker cb = CircuitBreakerRegistry.of(cbConfig).circuitBreaker("test-cb");

        RetryConfig retryConfig = RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(10))
                .retryExceptions(Exception.class)
                .ignoreExceptions(IllegalArgumentException.class)
                .build();
        Retry retry = RetryRegistry.of(retryConfig).retry("test-retry");

        WebClient webClient = WebClient.builder()
                .baseUrl("http://mock-percentage")
                .exchangeFunction(exchangeFn)
                .build();

        return new HttpPercentageProvider(webClient, cb, retry);
    }

    @Test
    @DisplayName("Retorna DynamicPercentage cuando el servicio responde 200")
    void deberiaRetornarPorcentajeCuandoServicioResponde200() {
        ExchangeFunction okResponse = req -> Mono.just(
                ClientResponse.create(HttpStatus.OK)
                        .header("Content-Type", "application/json")
                        .body("{\"value\": 10}")
                        .build()
        );

        StepVerifier.create(buildProvider(okResponse).getPercentage())
                .assertNext(pct ->
                        Assertions.assertThat(pct.value()).isEqualByComparingTo(BigDecimal.TEN))
                .verifyComplete();
    }

    @Test
    @DisplayName("Reintenta exactamente 3 veces cuando el servicio responde 500")
    void deberiaReintentarCuandoServicioResponde500() {
        AtomicInteger callCount = new AtomicInteger(0);

        // Siempre devuelve 500 → el Retry agota los 3 intentos y lanza error
        ExchangeFunction alwaysError = req -> {
            callCount.incrementAndGet();
            return Mono.just(ClientResponse.create(HttpStatus.INTERNAL_SERVER_ERROR).build());
        };

        StepVerifier.create(buildProvider(alwaysError).getPercentage())
                .expectError()
                .verify(Duration.ofSeconds(5));

        Assertions.assertThat(callCount.get()).isEqualTo(3);
    }

    @Test
    @DisplayName("Retorna porcentaje si el segundo intento tiene éxito")
    void deberiaRetornarPorcentajeSiSegundoIntentoTieneExito() {
        AtomicInteger callCount = new AtomicInteger(0);

        // Primera llamada: 500 (falla); segunda: 200 con valor 15
        ExchangeFunction failThenOk = req -> {
            if (callCount.incrementAndGet() == 1) {
                return Mono.just(ClientResponse.create(HttpStatus.INTERNAL_SERVER_ERROR).build());
            }
            return Mono.just(
                    ClientResponse.create(HttpStatus.OK)
                            .header("Content-Type", "application/json")
                            .body("{\"value\": 15}")
                            .build()
            );
        };

        StepVerifier.create(buildProvider(failThenOk).getPercentage())
                .assertNext(pct ->
                        Assertions.assertThat(pct.value())
                                .isEqualByComparingTo(new BigDecimal("15")))
                .verifyComplete();

        Assertions.assertThat(callCount.get()).isEqualTo(2);
    }
}

package cl.tenpo.challenge.infrastructure.adapter.in.web.rest;

import cl.tenpo.challenge.domain.calculation.CalculationResult;
import cl.tenpo.challenge.domain.calculation.port.in.CalculateUseCase;
import cl.tenpo.challenge.domain.shared.exception.ExternalServiceUnavailableException;
import cl.tenpo.challenge.infrastructure.adapter.in.web.error.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios del CalculationController usando WebTestClient sin contexto Spring Boot.
 * Spring Boot 4 eliminó @WebFluxTest; se usa WebTestClient.bindToController() directamente.
 * El handler de validación (WebExchangeBindException) lo gestiona GlobalExceptionHandler.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CalculationController — tests unitarios del controller")
class CalculationControllerTest {

    @Mock
    private CalculateUseCase calculateUseCase;

    private WebTestClient webTestClient;

    @BeforeEach
    void setup() {
        webTestClient = WebTestClient
                .bindToController(new CalculationController(calculateUseCase))
                .controllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/calculations → 200 con resultado correcto")
    void deberiaRetornar200ConResultadoCorrecto() {
        var resultado = new CalculationResult(
                new BigDecimal("5"), new BigDecimal("5"),
                BigDecimal.TEN, new BigDecimal("11.00"));
        when(calculateUseCase.calculate(any(), any())).thenReturn(Mono.just(resultado));

        webTestClient.post()
                .uri("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"num1": 5.00, "num2": 5.00}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result").isEqualTo(11.00)
                .jsonPath("$.percentage").isEqualTo(10.0)
                .jsonPath("$.num1").isEqualTo(5.0);
    }

    @Test
    @DisplayName("POST /api/v1/calculations → 400 cuando num1 es nulo")
    void deberiaRetornar400CuandoNum1EsNulo() {
        webTestClient.post()
                .uri("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"num2": 5.00}
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("POST /api/v1/calculations → 503 cuando servicio externo no disponible")
    void deberiaRetornar503CuandoServicioExternoNoDisponible() {
        when(calculateUseCase.calculate(any(), any()))
                .thenReturn(Mono.error(
                        new ExternalServiceUnavailableException("Servicio caído")));

        webTestClient.post()
                .uri("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"num1": 5.00, "num2": 5.00}
                        """)
                .exchange()
                .expectStatus().isEqualTo(503);
    }
}

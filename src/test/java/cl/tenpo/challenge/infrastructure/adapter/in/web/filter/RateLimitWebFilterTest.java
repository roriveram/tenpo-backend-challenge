package cl.tenpo.challenge.infrastructure.adapter.in.web.filter;

import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.WebHandler;

/**
 * Test unitario del RateLimitWebFilter — sin contexto Spring Boot.
 * Spring Boot 4 eliminó @WebFluxTest; se instancia el filtro directamente
 * con capacity=3 y se usa WebTestClient.bindToWebHandler() con un handler noop.
 *
 * Todas las peticiones de test tienen IP "unknown" (remoteAddress es null en mock),
 * por lo que comparten el mismo bucket y el 4to request debe recibir 429.
 */
@DisplayName("RateLimitWebFilter — límite de 3 peticiones por ventana")
class RateLimitWebFilterTest {

    private WebTestClient webTestClient;

    @BeforeEach
    void setup() {
        // Instancia el filtro con capacity=3 para que el 4to request falle.
        // Jackson 3.x usa JsonMapper (tools.jackson) — no se puede instanciar ObjectMapper directamente.
        RateLimitWebFilter filter = new RateLimitWebFilter(3, 3, 60, JsonMapper.builder().build());

        // Handler noop — sólo cierra la respuesta con 200 OK
        WebHandler noopHandler = exchange -> {
            exchange.getResponse().setStatusCode(HttpStatus.OK);
            return exchange.getResponse().setComplete();
        };

        webTestClient = WebTestClient
                .bindToWebHandler(noopHandler)
                .webFilter(filter)
                .build();
    }

    @Test
    @DisplayName("Los primeros 3 requests pasan; el 4to recibe 429 con Retry-After")
    void deberiaBloquearseDespuesDe3Requests() {
        String body = """
                {"num1": 1.0, "num2": 1.0}
                """;

        // Requests 1, 2, 3: no deben ser 429 (el filtro los pasa al handler)
        for (int i = 0; i < 3; i++) {
            webTestClient.post()
                    .uri("/api/v1/calculations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .exchange()
                    .expectStatus().value(status ->
                            org.assertj.core.api.Assertions.assertThat(status).isNotEqualTo(429));
        }

        // Request 4: debe recibir 429 con header Retry-After
        webTestClient.post()
                .uri("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isEqualTo(429)
                .expectHeader().exists("Retry-After")
                .expectHeader().value("X-RateLimit-Remaining", v ->
                        org.assertj.core.api.Assertions.assertThat(v).isEqualTo("0"));
    }
}

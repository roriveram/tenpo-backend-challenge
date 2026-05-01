package cl.tenpo.challenge.integration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

/**
 * Test de integración end-to-end (CH-B2, OL-5).
 *
 * - TestContainers: levanta PostgreSQL 16 real en Docker durante el test.
 * - Reactor Netty HttpServer: simula el servicio externo de porcentaje.
 *   Se usa Netty (ya en classpath por WebFlux) porque WireMock 3.9.1 requiere
 *   Jetty 11, incompatible con Jetty 12 que gestiona Spring Boot 4.
 * - @SpringBootTest RANDOM_PORT: levanta el contexto completo con Netty.
 *
 * @DynamicPropertySource: inyecta las URLs de TestContainers y el mock de Netty
 * en el contexto de Spring ANTES de que arranque el ApplicationContext.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    // Sube el rate limit para que múltiples requests del test no consuman los 3 tokens
    properties = {
        "app.rate-limit.capacity=100",
        "app.rate-limit.refill-tokens=100"
    }
)
@Testcontainers
@DisplayName("Integration Test — flujo completo end-to-end")
class CalculationIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    // Servidor Netty que simula el servicio externo de porcentaje
    static DisposableServer percentageMockServer;

    @BeforeAll
    static void startMockServer() {
        percentageMockServer = HttpServer.create()
                .port(0)   // puerto aleatorio para evitar conflictos
                .route(routes -> routes
                        .get("/percentage", (req, resp) ->
                                resp.header("Content-Type", "application/json")
                                        .sendString(Mono.just("{\"value\": 10}"))
                        )
                )
                .bindNow();
    }

    @AfterAll
    static void stopMockServer() {
        if (percentageMockServer != null) {
            percentageMockServer.dispose();
        }
    }

    /**
     * Inyecta las propiedades de TestContainers y el mock Netty dinámicamente.
     * Spring Boot lee estas propiedades antes de crear los beans (incluido WebClient).
     */
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // R2DBC URL para la aplicación (reemplaza localhost:5432)
        registry.add("spring.r2dbc.url", () ->
                "r2dbc:postgresql://" + postgres.getHost() + ":" +
                        postgres.getMappedPort(5432) + "/" + postgres.getDatabaseName());
        registry.add("spring.r2dbc.username", postgres::getUsername);
        registry.add("spring.r2dbc.password", postgres::getPassword);

        // Flyway necesita JDBC URL (usa driver JDBC, no R2DBC)
        registry.add("spring.flyway.url", postgres::getJdbcUrl);
        registry.add("spring.flyway.user", postgres::getUsername);
        registry.add("spring.flyway.password", postgres::getPassword);

        // Apunta al mock Netty en lugar del servicio externo real
        registry.add("app.percentage-service.url",
                () -> "http://localhost:" + percentageMockServer.port());
    }

    @LocalServerPort
    private int port;

    // En Spring Boot 4, WebTestClient ya no se autoconfigura en @SpringBootTest.
    // Se construye manualmente con bindToServer() apuntando al puerto aleatorio.
    private WebTestClient webTestClient;

    @BeforeEach
    void setupWebTestClient() {
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .responseTimeout(java.time.Duration.ofSeconds(10))
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/calculations → calcula (5+5)+10% = 11.00")
    void deberiaCalcularCorrectamenteEndToEnd() {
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
                .jsonPath("$.percentage").isEqualTo(10.0);
    }

    @Test
    @DisplayName("GET /api/v1/history → retorna lista paginada de historial")
    void deberiaRetornarHistorialPaginado() {
        // Primero hacemos un request para generar historial
        webTestClient.post()
                .uri("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"num1": 1.00, "num2": 2.00}
                        """)
                .exchange()
                .expectStatus().isOk();

        // El historial se persiste asíncronamente — pequeña espera
        try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        webTestClient.get()
                .uri("/api/v1/history?page=0&size=10")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.page").isEqualTo(0)
                .jsonPath("$.size").isEqualTo(10)
                .jsonPath("$.content").isArray();
    }

    @Test
    @DisplayName("X-Request-Id está presente en la respuesta")
    void deberiaIncluirRequestIdEnRespuesta() {
        webTestClient.post()
                .uri("/api/v1/calculations")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"num1": 1.00, "num2": 1.00}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().exists("X-Request-Id");
    }

    @Test
    @DisplayName("GET /actuator/health → UP")
    void deberiaRetornarHealthUp() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }
}

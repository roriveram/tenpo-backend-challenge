package cl.tenpo.challenge.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuración de OpenAPI/Swagger (CH-T3).
 * SpringDoc genera automáticamente el spec desde las anotaciones de los controllers.
 * Aquí configuramos metadata del API (título, versión, contacto, servidores).
 *
 * Accesible en: http://localhost:8080/swagger-ui.html
 * Spec JSON: http://localhost:8080/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Tenpo Backend Challenge API")
                        .description("""
                                API REST reactiva desarrollada con Spring Boot 4 + WebFlux.

                                **Funcionalidades:**
                                - `POST /api/v1/calculations`: Suma dos números y aplica un porcentaje dinámico externo.
                                - `GET /api/v1/history`: Historial paginado de todas las llamadas al API.

                                **Características técnicas:**
                                - Stack 100% reactivo (WebFlux + R2DBC)
                                - Rate limiting: 3 requests por minuto por IP (HTTP 429 con Retry-After)
                                - Resiliencia: Resilience4j (Retry 3 veces + Circuit Breaker)
                                - Caché de porcentaje: Caffeine con TTL de 30 minutos
                                - Trazabilidad: X-Request-Id en cada request y response
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Roberto Rivera")
                                .url("https://github.com/roriveram/tenpo-backend-challenge"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Servidor local"),
                        new Server()
                                .url("http://localhost:8080")
                                .description("Docker Compose (mismo puerto)")
                ));
    }
}

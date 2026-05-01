package cl.tenpo.challenge;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Verifica que el contexto de Spring Boot carga correctamente con el perfil de test.
// Se usa H2 en memoria para R2DBC y se deshabilita Flyway para no necesitar PostgreSQL.
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.MOCK,
    properties = {
        "spring.flyway.enabled=false",
        "spring.r2dbc.url=r2dbc:h2:mem:///testdb;DB_CLOSE_DELAY=-1",
        "spring.r2dbc.username=sa",
        "spring.r2dbc.password=",
        "app.percentage-service.url=http://localhost:9999"
    }
)
class ChallengeApplicationTests {

    @Test
    void contextLoads() {
    }
}

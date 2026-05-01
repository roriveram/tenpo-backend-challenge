package cl.tenpo.challenge.domain.shared;

import cl.tenpo.challenge.domain.shared.exception.ExternalServiceUnavailableException;
import cl.tenpo.challenge.domain.shared.exception.RateLimitExceededException;
import cl.tenpo.challenge.domain.shared.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import java.time.temporal.ChronoUnit;

@DisplayName("Domain shared — excepciones y Clock")
class DomainSharedTest {

    @Test
    @DisplayName("RateLimitExceededException retorna retryAfterSeconds correctamente")
    void rateLimitExcepcionRetornaRetryAfter() {
        RateLimitExceededException ex = new RateLimitExceededException("límite excedido", 42L);
        assertThat(ex.getMessage()).isEqualTo("límite excedido");
        assertThat(ex.getRetryAfterSeconds()).isEqualTo(42L);
    }

    @Test
    @DisplayName("ExternalServiceUnavailableException propaga mensaje y causa")
    void externalServiceExcepcionPropagaMensajeYCausa() {
        Throwable causa = new RuntimeException("timeout");
        ExternalServiceUnavailableException ex =
                new ExternalServiceUnavailableException("servicio caído", causa);
        assertThat(ex.getMessage()).isEqualTo("servicio caído");
        assertThat(ex.getCause()).isSameAs(causa);
    }

    @Test
    @DisplayName("Clock.system() retorna el instante actual del sistema")
    void clockSystemRetornaInstanteActual() {
        Clock clock = Clock.system();
        Instant before = Instant.now();
        Instant result = clock.now();
        Instant after = Instant.now();
        assertThat(result).isBetween(before.minusSeconds(1), after.plusSeconds(1));
    }
}

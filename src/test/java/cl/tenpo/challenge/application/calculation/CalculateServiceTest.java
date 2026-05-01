package cl.tenpo.challenge.application.calculation;

import cl.tenpo.challenge.domain.calculation.DynamicPercentage;
import cl.tenpo.challenge.domain.calculation.port.out.PercentageCachePort;
import cl.tenpo.challenge.domain.calculation.port.out.PercentageProviderPort;
import cl.tenpo.challenge.domain.shared.exception.ExternalServiceUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Test unitario del servicio de cálculo.
 * Usa Mockito para simular los puertos y StepVerifier para verificar Mono/Flux.
 *
 * StepVerifier: herramienta de Reactor Test que permite declarar la secuencia
 * esperada de eventos en un Mono/Flux (next, error, complete) de forma fluida.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CalculateService — lógica de orquestación")
class CalculateServiceTest {

    @Mock
    private PercentageProviderPort percentageProvider;

    @Mock
    private PercentageCachePort percentageCache;

    private CalculateService service;

    @BeforeEach
    void setUp() {
        service = new CalculateService(percentageProvider, percentageCache);
    }

    @Test
    @DisplayName("Calcula (5+5)+10% = 11.00 con proveedor disponible")
    void deberiaCalcularCorrectamenteConProveedorDisponible() {
        when(percentageProvider.getPercentage())
                .thenReturn(Mono.just(new DynamicPercentage(BigDecimal.TEN)));
        doNothing().when(percentageCache).cache(any());

        StepVerifier.create(service.calculate(new BigDecimal("5"), new BigDecimal("5")))
                .assertNext(result -> {
                    assert result.result().compareTo(new BigDecimal("11.00")) == 0;
                    assert result.percentage().compareTo(BigDecimal.TEN) == 0;
                })
                .verifyComplete();

        verify(percentageCache).cache(any(DynamicPercentage.class));
    }

    @Test
    @DisplayName("Usa caché cuando el proveedor externo falla")
    void deberiaUsarCacheWhenProveedorFalla() {
        when(percentageProvider.getPercentage())
                .thenReturn(Mono.error(new RuntimeException("Servicio caído")));
        when(percentageCache.getLastKnown())
                .thenReturn(Optional.of(new DynamicPercentage(new BigDecimal("10"))));

        StepVerifier.create(service.calculate(new BigDecimal("5"), new BigDecimal("5")))
                .assertNext(result -> {
                    assert result.result().compareTo(new BigDecimal("11.00")) == 0;
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Lanza ExternalServiceUnavailableException cuando falla el proveedor Y la caché está vacía")
    void deberiaLanzarExcepcionCuandoProveedorYCacheNoDisponibles() {
        when(percentageProvider.getPercentage())
                .thenReturn(Mono.error(new RuntimeException("Servicio caído")));
        when(percentageCache.getLastKnown())
                .thenReturn(Optional.empty());

        StepVerifier.create(service.calculate(new BigDecimal("5"), new BigDecimal("5")))
                .expectError(ExternalServiceUnavailableException.class)
                .verify();
    }

    @Test
    @DisplayName("Almacena en caché el porcentaje obtenido exitosamente")
    void deberiaAlmacenarEnCacheElPorcentajeObtenido() {
        var pct = new DynamicPercentage(new BigDecimal("15"));
        when(percentageProvider.getPercentage()).thenReturn(Mono.just(pct));
        doNothing().when(percentageCache).cache(pct);

        StepVerifier.create(service.calculate(BigDecimal.ONE, BigDecimal.ONE))
                .expectNextCount(1)
                .verifyComplete();

        verify(percentageCache, times(1)).cache(pct);
    }
}

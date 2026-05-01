package cl.tenpo.challenge.domain.calculation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Test unitario puro del dominio — sin Spring, sólo Java.
 * Verifica las invariantes del Value Object DynamicPercentage.
 */
@DisplayName("DynamicPercentage — Value Object de dominio")
class DynamicPercentageTest {

    @Test
    @DisplayName("Constructor acepta porcentaje válido")
    void deberiaCrearseConValorValido() {
        var pct = new DynamicPercentage(BigDecimal.TEN);
        assertThat(pct.value()).isEqualByComparingTo(BigDecimal.TEN);
    }

    @Test
    @DisplayName("Constructor rechaza porcentaje nulo")
    void deberiaRechazarValorNulo() {
        assertThatThrownBy(() -> new DynamicPercentage(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nulo");
    }

    @Test
    @DisplayName("Constructor rechaza porcentaje negativo")
    void deberiaRechazarValorNegativo() {
        assertThatThrownBy(() -> new DynamicPercentage(new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("applyTo calcula (5+5)+10% = 11")
    void deberiaAplicarPorcentajeCorrectamente() {
        var pct = new DynamicPercentage(BigDecimal.TEN); // 10%
        var suma = new BigDecimal("10"); // 5 + 5

        BigDecimal resultado = pct.applyTo(suma);

        assertThat(resultado).isEqualByComparingTo(new BigDecimal("11.0"));
    }

    @ParameterizedTest(name = "suma={0}, pct={1}% → {2}")
    @CsvSource({
            "10, 10, 11.0",
            "100, 50, 150.0",
            "200, 0,  200.0",
            "0,   10, 0.0"
    })
    @DisplayName("applyTo — casos parametrizados")
    void deberiaCalcularCorrectamenteVariasCombinaciones(
            String suma, String pct, String esperado) {
        var porcentaje = new DynamicPercentage(new BigDecimal(pct));
        BigDecimal resultado = porcentaje.applyTo(new BigDecimal(suma));
        assertThat(resultado).isEqualByComparingTo(new BigDecimal(esperado));
    }
}

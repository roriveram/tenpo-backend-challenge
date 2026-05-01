package cl.tenpo.challenge.domain.calculation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Test unitario del Value Object CalculationResult.
 * Verifica que el record rechaza invariantes inválidas.
 */
@DisplayName("CalculationResult — invariantes del Value Object")
class CalculationResultTest {

    @Test
    @DisplayName("Se crea correctamente con valores válidos")
    void deberiaCrearseConValoresValidos() {
        var result = new CalculationResult(
                new BigDecimal("5"), new BigDecimal("5"),
                new BigDecimal("10"), new BigDecimal("11.00"));

        assertThat(result.num1()).isEqualByComparingTo("5");
        assertThat(result.num2()).isEqualByComparingTo("5");
        assertThat(result.percentage()).isEqualByComparingTo("10");
        assertThat(result.result()).isEqualByComparingTo("11.00");
    }

    @Test
    @DisplayName("Rechaza num1 nulo")
    void deberiaRechazarNum1Nulo() {
        assertThatThrownBy(() -> new CalculationResult(
                null, BigDecimal.ONE, BigDecimal.TEN, BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Rechaza porcentaje negativo")
    void deberiaRechazarPorcentajeNegativo() {
        assertThatThrownBy(() -> new CalculationResult(
                BigDecimal.ONE, BigDecimal.ONE,
                new BigDecimal("-1"), BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

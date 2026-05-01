package cl.tenpo.challenge.domain.shared.time;

import java.time.Instant;

/**
 * Interfaz de reloj del dominio — abstrae el tiempo para facilitar tests.
 * En producción se inyecta SystemClock; en tests, un mock con tiempo fijo.
 * Principio de Inversión de Dependencias (DIP de SOLID): el dominio define
 * la abstracción, la infraestructura provee la implementación.
 */
public interface Clock {

    /** Retorna el instante actual en UTC. */
    Instant now();

    /** Implementación de producción: usa el reloj del sistema. */
    static Clock system() {
        return Instant::now;
    }
}

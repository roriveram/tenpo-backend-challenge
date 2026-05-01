package cl.tenpo.challenge.domain.shared.exception;

/**
 * Excepción de dominio — el servicio externo no está disponible (CH-F2).
 * Se lanza cuando Resilience4j agota los reintentos o el circuito está abierto
 * y la caché de Caffeine tampoco tiene un valor reciente.
 * El GlobalExceptionHandler la mapea a HTTP 503 Service Unavailable.
 */
public class ExternalServiceUnavailableException extends DomainException {

    public ExternalServiceUnavailableException(String message) {
        super(message);
    }

    public ExternalServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}

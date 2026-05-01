package cl.tenpo.challenge.domain.shared.exception;

/**
 * Excepción de dominio — se excedió el límite de requests por minuto (CH-F4).
 * El RateLimitWebFilter la usa para generar la respuesta HTTP 429 con
 * los headers X-RateLimit-* y Retry-After.
 */
public class RateLimitExceededException extends DomainException {

    private final long retryAfterSeconds;

    public RateLimitExceededException(String message, long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /** Segundos que el cliente debe esperar antes de reintentar. */
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}

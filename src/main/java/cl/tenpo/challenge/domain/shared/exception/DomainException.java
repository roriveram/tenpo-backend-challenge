package cl.tenpo.challenge.domain.shared.exception;

/**
 * Excepción base del dominio — todas las excepciones de negocio la extienden.
 * Permite atrapar errores de dominio con un solo catch en los handlers.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}

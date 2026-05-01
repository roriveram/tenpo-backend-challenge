package cl.tenpo.challenge.infrastructure.adapter.in.web.error;

import cl.tenpo.challenge.domain.shared.exception.ExternalServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Manejador global de errores HTTP (CH-F5).
 * Intercepta excepciones lanzadas en los controllers y las mapea a
 * respuestas ProblemDetail (RFC 7807) con información descriptiva.
 *
 * Importante: NO captura excepciones de WebFilters (como RateLimitWebFilter)
 * — esas se manejan directamente en el filtro escribiendo la respuesta.
 *
 * Nunca filtra stack traces al cliente (OWASP A05: Security Misconfiguration).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String BASE_ERROR_URI = "https://tenpo.cl/errors/";

    /**
     * Errores de validación (Bean Validation): num1 nulo, valor negativo, etc.
     * Mapea a HTTP 400 con lista de campos inválidos.
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ProblemDetail>> handleValidation(
            WebExchangeBindException ex, ServerWebExchange exchange) {

        List<Map<String, String>> errores = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> Map.of(
                        "campo", fe.getField(),
                        "mensaje", fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "inválido",
                        "valorRechazado", fe.getRejectedValue() != null ? fe.getRejectedValue().toString() : "null"
                ))
                .collect(Collectors.toList());

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Los datos enviados no son válidos");
        pd.setType(URI.create(BASE_ERROR_URI + "validation-error"));
        pd.setTitle("Error de Validación");
        pd.setProperty("errors", errores);
        enrichWithContext(pd, exchange);

        log.debug("Error de validación: {}", errores);
        return Mono.just(ResponseEntity.badRequest().body(pd));
    }

    /**
     * Servicio externo no disponible (agotó retries + caché vacía).
     * Mapea a HTTP 503 con mensaje descriptivo.
     */
    @ExceptionHandler(ExternalServiceUnavailableException.class)
    public Mono<ResponseEntity<ProblemDetail>> handleServiceUnavailable(
            ExternalServiceUnavailableException ex, ServerWebExchange exchange) {

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE,
                "El servicio de porcentaje no está disponible temporalmente. " +
                        "Se agotaron los 3 reintentos y no hay valor en caché.");
        pd.setType(URI.create(BASE_ERROR_URI + "service-unavailable"));
        pd.setTitle("Servicio No Disponible");
        enrichWithContext(pd, exchange);

        log.error("Servicio externo no disponible: {}", ex.getMessage());
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(pd));
    }

    /**
     * Excepción genérica — captura cualquier error no manejado.
     * Mapea a HTTP 500 SIN revelar detalles internos al cliente.
     */
    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ProblemDetail>> handleGeneric(
            Exception ex, ServerWebExchange exchange) {

        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado. Por favor intenta nuevamente.");
        pd.setType(URI.create(BASE_ERROR_URI + "internal-error"));
        pd.setTitle("Error Interno del Servidor");
        enrichWithContext(pd, exchange);

        // Log con stack trace completo para debugging, pero NO se envía al cliente
        log.error("Error no manejado en {}: {}",
                exchange.getRequest().getPath().value(), ex.getMessage(), ex);

        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(pd));
    }

    /**
     * Enriquece el ProblemDetail con contexto del request (requestId, path, timestamp).
     * Lee el requestId del Reactor Context si está disponible.
     */
    private void enrichWithContext(ProblemDetail pd, ServerWebExchange exchange) {
        pd.setInstance(URI.create(exchange.getRequest().getPath().value()));
        pd.setProperty("timestamp", Instant.now().toString());

        // Intenta leer el requestId del header de respuesta (ya fue seteado por RequestIdWebFilter)
        String requestId = exchange.getResponse().getHeaders()
                .getFirst("X-Request-Id");
        if (requestId != null) {
            pd.setProperty("requestId", requestId);
        }
    }
}

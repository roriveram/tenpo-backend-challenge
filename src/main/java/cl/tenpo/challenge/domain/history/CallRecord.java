package cl.tenpo.challenge.domain.history;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidad de dominio — registro de una llamada al API (CH-F3).
 * Almacena todos los metadatos de un request/response para el historial.
 * Clase mutable (no record) porque el responseStatus y responsebody
 * se completan después de que el request termina.
 */
public class CallRecord {

    private final UUID id;
    private final String requestId;       // Trace ID (header X-Request-Id)
    private final Instant occurredAt;
    private final String httpMethod;
    private final String endpoint;
    private final String queryParams;
    private final String requestBody;     // truncado a 4 KB
    private Integer responseStatus;
    private String responseBody;          // truncado a 4 KB
    private String errorMessage;
    private Long durationMs;

    public CallRecord(String requestId, String httpMethod, String endpoint,
                      String queryParams, String requestBody) {
        this.id = UUID.randomUUID();
        this.requestId = requestId;
        this.occurredAt = Instant.now();
        this.httpMethod = httpMethod;
        this.endpoint = endpoint;
        this.queryParams = queryParams;
        this.requestBody = requestBody;
    }

    /**
     * Completa el registro con la información de respuesta exitosa.
     */
    public void complete(int responseStatus, String responseBody, long durationMs) {
        this.responseStatus = responseStatus;
        this.responseBody = responseBody;
        this.durationMs = durationMs;
    }

    /**
     * Completa el registro con la información de un error.
     */
    public void completeWithError(int responseStatus, String errorMessage, long durationMs) {
        this.responseStatus = responseStatus;
        this.errorMessage = errorMessage;
        this.durationMs = durationMs;
    }

    // ===== Getters (sin setters — el estado se modifica sólo con métodos de dominio) =====

    public UUID getId() { return id; }
    public String getRequestId() { return requestId; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getHttpMethod() { return httpMethod; }
    public String getEndpoint() { return endpoint; }
    public String getQueryParams() { return queryParams; }
    public String getRequestBody() { return requestBody; }
    public Integer getResponseStatus() { return responseStatus; }
    public String getResponseBody() { return responseBody; }
    public String getErrorMessage() { return errorMessage; }
    public Long getDurationMs() { return durationMs; }
}

package cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto;

import cl.tenpo.challenge.domain.history.CallRecord;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO de respuesta para un registro del historial de llamadas (CH-F3).
 */
@Schema(description = "Registro de una llamada al API en el historial")
public record CallRecordResponse(

        @Schema(description = "Identificador único del registro")
        UUID id,

        @Schema(description = "Trace ID del request (header X-Request-Id)")
        String requestId,

        @Schema(description = "Fecha y hora de la llamada en UTC")
        Instant occurredAt,

        @Schema(description = "Método HTTP")
        String httpMethod,

        @Schema(description = "Endpoint invocado", example = "/api/v1/calculations")
        String endpoint,

        @Schema(description = "Parámetros de query string")
        String queryParams,

        @Schema(description = "Body del request (truncado a 4 KB)")
        String requestBody,

        @Schema(description = "Código de respuesta HTTP", example = "200")
        Integer responseStatus,

        @Schema(description = "Body de la respuesta (truncado a 4 KB)")
        String responseBody,

        @Schema(description = "Mensaje de error si el request falló")
        String errorMessage,

        @Schema(description = "Duración del request en milisegundos")
        Long durationMs
) {
    /** Factory method — convierte la entidad de dominio al DTO. */
    public static CallRecordResponse from(CallRecord record) {
        return new CallRecordResponse(
                record.getId(),
                record.getRequestId(),
                record.getOccurredAt(),
                record.getHttpMethod(),
                record.getEndpoint(),
                record.getQueryParams(),
                record.getRequestBody(),
                record.getResponseStatus(),
                record.getResponseBody(),
                record.getErrorMessage(),
                record.getDurationMs()
        );
    }
}

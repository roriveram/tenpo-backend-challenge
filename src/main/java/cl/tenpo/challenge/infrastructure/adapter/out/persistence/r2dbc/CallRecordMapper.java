package cl.tenpo.challenge.infrastructure.adapter.out.persistence.r2dbc;

import cl.tenpo.challenge.domain.history.CallRecord;
import org.springframework.stereotype.Component;

/**
 * Mapper — convierte entre la entidad R2DBC (infraestructura) y
 * la entidad de dominio (CallRecord). Aísla el dominio del modelo de persistencia.
 * Principio de Responsabilidad Única (SRP de SOLID).
 */
@Component
public class CallRecordMapper {

    /** Convierte entidad de dominio a entidad R2DBC para persistir. */
    public CallHistoryEntity toEntity(CallRecord record) {
        return CallHistoryEntity.builder()
                .id(record.getId())
                .requestId(record.getRequestId())
                .occurredAt(record.getOccurredAt())
                .httpMethod(record.getHttpMethod())
                .endpoint(record.getEndpoint())
                .queryParams(record.getQueryParams())
                .requestBody(record.getRequestBody())
                .responseStatus(record.getResponseStatus())
                .responseBody(record.getResponseBody())
                .errorMessage(record.getErrorMessage())
                .durationMs(record.getDurationMs())
                .build();
    }

    /** Convierte entidad R2DBC a entidad de dominio para retornar al caller. */
    public CallRecord toDomain(CallHistoryEntity entity) {
        CallRecord record = new CallRecord(
                entity.getRequestId(),
                entity.getHttpMethod(),
                entity.getEndpoint(),
                entity.getQueryParams(),
                entity.getRequestBody()
        );
        if (entity.getResponseStatus() != null) {
            if (entity.getErrorMessage() != null) {
                record.completeWithError(entity.getResponseStatus(),
                        entity.getErrorMessage(),
                        entity.getDurationMs() != null ? entity.getDurationMs() : 0L);
            } else {
                record.complete(entity.getResponseStatus(),
                        entity.getResponseBody(),
                        entity.getDurationMs() != null ? entity.getDurationMs() : 0L);
            }
        }
        return record;
    }
}

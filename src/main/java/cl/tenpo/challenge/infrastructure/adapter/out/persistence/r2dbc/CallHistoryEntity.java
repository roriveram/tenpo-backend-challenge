package cl.tenpo.challenge.infrastructure.adapter.out.persistence.r2dbc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidad R2DBC — representa una fila de la tabla call_history en PostgreSQL.
 * NO es un record porque Spring Data R2DBC necesita setters para el mapping.
 * Los nombres de columna siguen snake_case (convención SQL).
 *
 * Implementa Persistable<UUID> para forzar siempre INSERT en repository.save().
 * Sin esto, Spring Data R2DBC detecta que el @Id es non-null y llama UPDATE,
 * que no encuentra la fila (silencioso, sin error) y no persiste nada.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("call_history")
public class CallHistoryEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column("request_id")
    private String requestId;

    @Column("occurred_at")
    private Instant occurredAt;

    @Column("http_method")
    private String httpMethod;

    @Column("endpoint")
    private String endpoint;

    @Column("query_params")
    private String queryParams;

    @Column("request_body")
    private String requestBody;

    @Column("response_status")
    private Integer responseStatus;

    @Column("response_body")
    private String responseBody;

    @Column("error_message")
    private String errorMessage;

    @Column("duration_ms")
    private Long durationMs;

    /**
     * call_history es un log de auditoría inmutable — los registros sólo se insertan,
     * nunca se actualizan. Retornar true siempre garantiza que repository.save()
     * use INSERT en lugar de UPDATE, independientemente de si el ID está seteado.
     */
    @Override
    public boolean isNew() {
        return true;
    }
}

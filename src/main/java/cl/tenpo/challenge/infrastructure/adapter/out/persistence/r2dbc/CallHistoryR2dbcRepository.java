package cl.tenpo.challenge.infrastructure.adapter.out.persistence.r2dbc;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repositorio R2DBC reactivo para el historial de llamadas.
 * Spring Data genera la implementación en tiempo de ejecución.
 * Las queries custom usan SQL nativo porque R2DBC no tiene QueryDSL.
 */
public interface CallHistoryR2dbcRepository extends ReactiveCrudRepository<CallHistoryEntity, UUID> {

    /**
     * Retorna registros paginados ordenados por fecha descendente (más reciente primero).
     * LIMIT y OFFSET implementan la paginación directamente en SQL (eficiente).
     */
    @Query("SELECT * FROM call_history ORDER BY occurred_at DESC LIMIT :limit OFFSET :offset")
    Flux<CallHistoryEntity> findAllPaged(int limit, int offset);

    /**
     * Cuenta el total de registros para calcular el número de páginas.
     * Se ejecuta en paralelo con findAllPaged usando Mono.zip en el adaptador.
     */
    @Query("SELECT COUNT(*) FROM call_history")
    Mono<Long> countAll();
}

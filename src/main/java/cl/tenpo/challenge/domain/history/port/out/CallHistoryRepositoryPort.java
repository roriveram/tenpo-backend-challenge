package cl.tenpo.challenge.domain.history.port.out;

import cl.tenpo.challenge.domain.history.CallRecord;
import cl.tenpo.challenge.domain.history.PageQuery;
import cl.tenpo.challenge.domain.history.PageResult;
import reactor.core.publisher.Mono;

/**
 * Puerto de salida — repositorio del historial de llamadas (CH-F3).
 * El dominio define este contrato; la infraestructura lo implementa con R2DBC.
 */
public interface CallHistoryRepositoryPort {

    /**
     * Persiste un nuevo registro de llamada en PostgreSQL.
     */
    Mono<Void> save(CallRecord record);

    /**
     * Retorna una página del historial ordenada por fecha descendente.
     */
    Mono<PageResult<CallRecord>> findAll(PageQuery query);
}

package cl.tenpo.challenge.domain.history.port.in;

import cl.tenpo.challenge.domain.history.CallRecord;
import cl.tenpo.challenge.domain.history.PageQuery;
import cl.tenpo.challenge.domain.history.PageResult;
import reactor.core.publisher.Mono;

/**
 * Puerto de entrada — consulta paginada del historial (CH-F3).
 * Implementado por QueryHistoryService en la capa de aplicación.
 */
public interface QueryHistoryUseCase {

    /**
     * Retorna una página del historial de llamadas ordenado por fecha descendente.
     *
     * @param query parámetros de paginación (página, tamaño, orden)
     * @return Mono con la página de registros
     */
    Mono<PageResult<CallRecord>> query(PageQuery query);
}

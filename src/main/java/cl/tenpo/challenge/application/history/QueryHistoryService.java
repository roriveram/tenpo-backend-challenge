package cl.tenpo.challenge.application.history;

import cl.tenpo.challenge.domain.history.CallRecord;
import cl.tenpo.challenge.domain.history.PageQuery;
import cl.tenpo.challenge.domain.history.PageResult;
import cl.tenpo.challenge.domain.history.port.in.QueryHistoryUseCase;
import cl.tenpo.challenge.domain.history.port.out.CallHistoryRepositoryPort;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Servicio de aplicación — consulta paginada del historial (CH-F3).
 * Delega al repositorio R2DBC y retorna el resultado ya paginado.
 */
@Service
public class QueryHistoryService implements QueryHistoryUseCase {

    private final CallHistoryRepositoryPort repository;

    public QueryHistoryService(CallHistoryRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Mono<PageResult<CallRecord>> query(PageQuery query) {
        return repository.findAll(query);
    }
}

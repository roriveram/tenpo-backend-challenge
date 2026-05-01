package cl.tenpo.challenge.infrastructure.adapter.out.persistence.r2dbc;

import cl.tenpo.challenge.domain.history.CallRecord;
import cl.tenpo.challenge.domain.history.PageQuery;
import cl.tenpo.challenge.domain.history.PageResult;
import cl.tenpo.challenge.domain.history.port.out.CallHistoryRepositoryPort;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Adaptador de salida — implementa el puerto de repositorio usando R2DBC.
 * Traduce entre el modelo de dominio y el modelo de persistencia mediante el mapper.
 * La paginación combina dos queries en paralelo con Mono.zip (eficiente).
 */
@Component
public class CallHistoryR2dbcAdapter implements CallHistoryRepositoryPort {

    private final CallHistoryR2dbcRepository repository;
    private final CallRecordMapper mapper;

    public CallHistoryR2dbcAdapter(CallHistoryR2dbcRepository repository,
                                   CallRecordMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Mono<Void> save(CallRecord record) {
        return repository.save(mapper.toEntity(record)).then();
    }

    @Override
    public Mono<PageResult<CallRecord>> findAll(PageQuery query) {
        // Ejecutamos la query de datos y la query de conteo en PARALELO con Mono.zip.
        // Esto es más eficiente que secuenciarlas (no esperamos el count antes de pedir datos).
        Mono<List<CallRecord>> contentMono = repository
                .findAllPaged(query.size(), query.offset())
                .map(mapper::toDomain)
                .collectList();

        Mono<Long> countMono = repository.countAll();

        return Mono.zip(contentMono, countMono)
                .map(tuple -> new PageResult<>(
                        tuple.getT1(),
                        tuple.getT2(),
                        query.page(),
                        query.size()
                ));
    }
}

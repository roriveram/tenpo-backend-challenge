package cl.tenpo.challenge.application.history;

import cl.tenpo.challenge.domain.history.CallRecord;
import cl.tenpo.challenge.domain.history.port.in.RecordCallUseCase;
import cl.tenpo.challenge.domain.history.port.out.CallHistoryRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Servicio de aplicación — registra una llamada en el historial (CH-F3).
 * Delega la persistencia al repositorio R2DBC a través del puerto de salida.
 */
@Service
public class RecordCallService implements RecordCallUseCase {

    private static final Logger log = LoggerFactory.getLogger(RecordCallService.class);

    private final CallHistoryRepositoryPort repository;

    public RecordCallService(CallHistoryRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public Mono<Void> record(CallRecord record) {
        return repository.save(record)
                .doOnSuccess(v -> log.debug("Historial persistido: requestId={}, endpoint={}",
                        record.getRequestId(), record.getEndpoint()))
                .doOnError(e -> log.warn("Error al persistir historial: requestId={}, causa={}",
                        record.getRequestId(), e.getMessage()));
    }
}

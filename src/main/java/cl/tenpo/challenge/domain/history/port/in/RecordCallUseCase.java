package cl.tenpo.challenge.domain.history.port.in;

import cl.tenpo.challenge.domain.history.CallRecord;
import reactor.core.publisher.Mono;

/**
 * Puerto de entrada — registra una llamada en el historial (CH-F3).
 * Implementado por RecordCallService en la capa de aplicación.
 * Se invoca de forma asíncrona (fire-and-forget) desde HistoryRecordingWebFilter.
 */
public interface RecordCallUseCase {

    /**
     * Persiste el registro de llamada de forma asíncrona.
     * Los errores de persistencia se loguean pero NO se propagan al cliente.
     *
     * @param record registro con los datos del request/response
     * @return Mono<Void> — el caller hace subscribe() y no espera el resultado
     */
    Mono<Void> record(CallRecord record);
}

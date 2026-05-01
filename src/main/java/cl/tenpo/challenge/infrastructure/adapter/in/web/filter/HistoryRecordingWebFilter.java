package cl.tenpo.challenge.infrastructure.adapter.in.web.filter;

import cl.tenpo.challenge.domain.history.CallRecord;
import cl.tenpo.challenge.domain.history.port.in.RecordCallUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * WebFilter de Historial — registra cada llamada al API de forma asíncrona (CH-F3).
 * El registro NO bloquea la respuesta al cliente: usa fire-and-forget reactivo
 * con Schedulers.boundedElastic() según el plan-v2 §4.7.
 *
 * Captura:
 *   - Metadata del request (método, endpoint, query params) disponible al inicio
 *   - requestId del Reactor Context (inyectado por RequestIdWebFilter)
 *   - Código de respuesta HTTP después de que el chain.filter() completa
 *   - Duración total del request en milisegundos
 *
 * El body del request/response NO se captura en este filtro para mantenerlo simple
 * y no afectar el flujo del buffer reactivo. El requestBody está disponible en
 * los controllers (después de deserialización) pero no en un WebFilter genérico
 * sin decorar el request.
 *
 * Rutas excluidas: /actuator/**, /swagger-ui/**, /v3/api-docs/** (no son del negocio).
 */
@Component
public class HistoryRecordingWebFilter implements WebFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(HistoryRecordingWebFilter.class);

    private final RecordCallUseCase recordCallUseCase;

    public HistoryRecordingWebFilter(RecordCallUseCase recordCallUseCase) {
        this.recordCallUseCase = recordCallUseCase;
    }

    @Override
    public int getOrder() {
        // Tercero en la pipeline: después de RequestId y RateLimit
        return Ordered.HIGHEST_PRECEDENCE + 2;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // Sólo registramos endpoints del negocio (/api/v1/**)
        if (!path.startsWith("/api/")) {
            return chain.filter(exchange);
        }

        long startTime = System.currentTimeMillis();
        String httpMethod = exchange.getRequest().getMethod().name();
        String endpoint = path;
        String queryParams = exchange.getRequest().getURI().getRawQuery();

        return Mono.deferContextual(ctx -> {
            // Extrae el requestId del Reactor Context (inyectado por RequestIdWebFilter)
            String requestId = ctx.getOrDefault(
                    RequestIdWebFilter.REQUEST_ID_CONTEXT_KEY, "no-id");

            return chain.filter(exchange)
                    .doFinally(signalType -> {
                        // doFinally se ejecuta SIN IMPORTAR si fue éxito, error o cancelación
                        long durationMs = System.currentTimeMillis() - startTime;
                        // El status code ya está disponible en el exchange porque el chain lo seteó
                        int statusCode = exchange.getResponse().getStatusCode() != null
                                ? exchange.getResponse().getStatusCode().value()
                                : 0;

                        CallRecord record = new CallRecord(
                                requestId, httpMethod, endpoint, queryParams, null);

                        if (statusCode >= 400) {
                            record.completeWithError(statusCode,
                                    "HTTP " + statusCode, durationMs);
                        } else {
                            record.complete(statusCode, null, durationMs);
                        }

                        // FIRE-AND-FORGET: subscribeOn(boundedElastic) asegura que el insert
                        // no bloquea el event loop de Netty y no retrasa la respuesta al cliente.
                        recordCallUseCase.record(record)
                                .subscribeOn(Schedulers.boundedElastic())
                                .doOnError(e -> log.warn(
                                        "No se pudo persistir historial: requestId={}, error={}",
                                        requestId, e.getMessage()))
                                .subscribe();
                    });
        });
    }
}

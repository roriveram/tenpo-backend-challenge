package cl.tenpo.challenge.infrastructure.adapter.in.web.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * WebFilter de Trace ID — primer filtro en la pipeline (CH plan-v2 §3.2).
 * Genera o propaga el X-Request-Id como identificador único del request.
 *
 * Flujo:
 *   1. Lee X-Request-Id del header entrante (si el cliente lo envía, lo respetamos).
 *   2. Si no existe, genera un UUID nuevo.
 *   3. Agrega el requestId al Reactor Context (viaja con el Mono/Flux a lo largo de la cadena).
 *   4. Agrega X-Request-Id al header de respuesta (el cliente puede correlacionar).
 *
 * El Reactor Context es el equivalente reactivo del ThreadLocal/MDC:
 * permite propagar datos sin atarlos a un hilo específico (WebFlux puede cambiar de hilo).
 */
@Component
public class RequestIdWebFilter implements WebFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestIdWebFilter.class);
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String REQUEST_ID_CONTEXT_KEY = "requestId";

    @Override
    public int getOrder() {
        // Prioridad más alta: este filtro debe correr primero para que todos
        // los logs subsiguientes tengan el requestId disponible.
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String requestId = exchange.getRequest().getHeaders().getFirst(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        final String finalRequestId = requestId;

        // Agrega el requestId al header de respuesta para trazabilidad del cliente
        exchange.getResponse().getHeaders().set(REQUEST_ID_HEADER, finalRequestId);

        log.debug("Request iniciado: requestId={}, method={}, path={}",
                finalRequestId, exchange.getRequest().getMethod(),
                exchange.getRequest().getPath().value());

        // contextWrite inyecta el requestId en el Reactor Context de TODA la cadena reactiva
        // Cualquier operador downstream puede leerlo con Mono.deferContextual(ctx -> ...)
        return chain.filter(exchange)
                .contextWrite(ctx -> ctx.put(REQUEST_ID_CONTEXT_KEY, finalRequestId));
    }
}

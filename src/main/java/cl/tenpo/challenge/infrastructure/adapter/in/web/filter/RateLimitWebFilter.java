package cl.tenpo.challenge.infrastructure.adapter.in.web.filter;

import tools.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebFilter de Rate Limiting — limita a 3 RPM por IP (CH-F4, plan-v2 §4.6).
 * Usa Bucket4j con el algoritmo token-bucket: cada IP tiene un "balde"
 * con N tokens que se recargan cada 60 segundos.
 *
 * Cuando el balde está vacío → HTTP 429 con headers:
 *   - X-RateLimit-Limit: capacidad total del bucket
 *   - X-RateLimit-Remaining: tokens restantes (0)
 *   - Retry-After: segundos hasta la próxima recarga
 *
 * tryConsume() es una operación atómica (CAS) no bloqueante — segura para
 * llamar directamente en el event loop de Netty.
 */
@Component
public class RateLimitWebFilter implements WebFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RateLimitWebFilter.class);

    private final long capacity;
    private final long refillTokens;
    private final long refillPeriodSeconds;
    private final ObjectMapper objectMapper;

    // Mapa IP → Bucket (se crea uno por IP cuando se ve por primera vez)
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitWebFilter(
            @Value("${app.rate-limit.capacity:3}") long capacity,
            @Value("${app.rate-limit.refill-tokens:3}") long refillTokens,
            @Value("${app.rate-limit.refill-period-seconds:60}") long refillPeriodSeconds,
            ObjectMapper objectMapper) {
        this.capacity = capacity;
        this.refillTokens = refillTokens;
        this.refillPeriodSeconds = refillPeriodSeconds;
        this.objectMapper = objectMapper;
    }

    @Override
    public int getOrder() {
        // Segundo en la pipeline: después de RequestIdWebFilter pero antes del historial.
        // Rechazamos rápido antes de gastar recursos en procesar el request.
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // Rutas que excluimos del rate limiting (observabilidad, documentación)
        String path = exchange.getRequest().getPath().value();
        if (path.startsWith("/actuator") || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs") || path.startsWith("/webjars")) {
            return chain.filter(exchange);
        }

        String clientIp = resolveClientIp(exchange);
        Bucket bucket = buckets.computeIfAbsent(clientIp, k -> createBucket());

        // ConsumptionProbe nos da tokens restantes y tiempo de espera además del resultado booleano
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            // Agrega headers informativos incluso en respuestas exitosas
            exchange.getResponse().getHeaders().set("X-RateLimit-Limit", String.valueOf(capacity));
            exchange.getResponse().getHeaders().set("X-RateLimit-Remaining",
                    String.valueOf(probe.getRemainingTokens()));
            return chain.filter(exchange);
        }

        // Calcula segundos hasta la próxima recarga (nanoseconds → seconds)
        long retryAfterSeconds = Math.ceilDiv(probe.getNanosToWaitForRefill(), 1_000_000_000L);
        log.warn("Rate limit excedido para IP={}, retryAfter={}s", clientIp, retryAfterSeconds);

        return writeRateLimitResponse(exchange, retryAfterSeconds, path);
    }

    /** Crea un bucket nuevo con la configuración global. */
    private Bucket createBucket() {
        Bandwidth limit = Bandwidth.builder()
                .capacity(capacity)
                .refillGreedy(refillTokens, Duration.ofSeconds(refillPeriodSeconds))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    /**
     * Escribe directamente la respuesta HTTP 429 en el exchange reactivo.
     * No podemos usar @ExceptionHandler porque este filtro corre ANTES de los controllers.
     * Responde con formato ProblemDetail (RFC 7807) para consistencia.
     */
    private Mono<Void> writeRateLimitResponse(ServerWebExchange exchange,
                                               long retryAfterSeconds, String path) {
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        exchange.getResponse().getHeaders().set("X-RateLimit-Limit", String.valueOf(capacity));
        exchange.getResponse().getHeaders().set("X-RateLimit-Remaining", "0");
        exchange.getResponse().getHeaders().set("Retry-After", String.valueOf(retryAfterSeconds));

        Map<String, Object> body = Map.of(
                "type", "https://tenpo.cl/errors/rate-limit-exceeded",
                "title", "Too Many Requests",
                "status", 429,
                "detail", String.format(
                        "Has excedido el límite de %d requests por minuto. Reintenta en %d segundos.",
                        capacity, retryAfterSeconds),
                "instance", path,
                "timestamp", Instant.now().toString(),
                "retryAfterSeconds", retryAfterSeconds
        );

        // Jackson 3.x usa excepciones no chequeadas — no requiere try/catch
        byte[] bytes = objectMapper.writeValueAsBytes(body);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    /** Obtiene la IP real del cliente considerando proxies (X-Forwarded-For). */
    private String resolveClientIp(ServerWebExchange exchange) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            // X-Forwarded-For puede tener múltiples IPs: "client, proxy1, proxy2"
            return forwarded.split(",")[0].trim();
        }
        var remoteAddress = exchange.getRequest().getRemoteAddress();
        return remoteAddress != null ? remoteAddress.getAddress().getHostAddress() : "unknown";
    }
}

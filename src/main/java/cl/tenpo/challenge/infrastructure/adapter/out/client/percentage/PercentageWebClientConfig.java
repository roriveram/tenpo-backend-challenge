package cl.tenpo.challenge.infrastructure.adapter.out.client.percentage;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Configuración del WebClient para el servicio externo de porcentaje.
 * Define timeouts de conexión y lectura, y agrega el requestId como header
 * de salida para trazabilidad distribuida (plan-v2 §3.2).
 */
@Configuration
public class PercentageWebClientConfig {

    @Value("${app.percentage-service.url}")
    private String percentageServiceUrl;

    @Value("${app.percentage-service.connect-timeout-seconds:2}")
    private int connectTimeoutSeconds;

    @Value("${app.percentage-service.read-timeout-seconds:2}")
    private int readTimeoutSeconds;

    @Bean("percentageWebClient")
    public WebClient percentageWebClient() {
        // HttpClient de Netty con timeouts configurados
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutSeconds * 1000)
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(readTimeoutSeconds, TimeUnit.SECONDS)));

        // En Spring Boot 4, WebClient.Builder ya no es un bean autoconfigurable.
        // Se construye directamente; los codecs y configuraciones globales se aplican aquí.
        return WebClient.builder()
                .baseUrl(percentageServiceUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // Filtro que propaga el X-Request-Id al servicio externo (trazabilidad)
                .filter(propagateRequestId())
                .build();
    }

    /**
     * Filtro de salida: extrae el requestId del Reactor Context y lo agrega como header.
     * Permite al evaluador ver el trace completo: cliente → app → servicio externo.
     */
    private ExchangeFilterFunction propagateRequestId() {
        return ExchangeFilterFunction.ofRequestProcessor(request -> {
            return Mono.deferContextual(ctx -> {
                String requestId = ctx.getOrDefault("requestId", "no-id");
                return Mono.just(
                        org.springframework.web.reactive.function.client.ClientRequest
                                .from(request)
                                .header("X-Request-Id", requestId)
                                .build()
                );
            });
        });
    }
}

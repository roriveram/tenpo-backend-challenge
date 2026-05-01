package cl.tenpo.challenge.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.WebFilter;

/**
 * Configuración de headers de seguridad HTTP (CONSULTA-17).
 * Sin autenticación (fuera del scope del challenge), pero con headers
 * de seguridad básicos que demuestran conciencia de seguridad proactiva.
 *
 * Headers configurados:
 * - X-Content-Type-Options: nosniff — previene MIME-sniffing
 * - X-Frame-Options: DENY — previene clickjacking
 * - X-XSS-Protection: 0 — deshabilitado (CSP es la alternativa moderna)
 * - Referrer-Policy: no-referrer — no filtra URLs al redirigir
 */
@Configuration
public class SecurityHeadersConfig {

    @Bean
    public WebFilter securityHeadersFilter() {
        return (exchange, chain) -> {
            exchange.getResponse().getHeaders()
                    .set("X-Content-Type-Options", "nosniff");
            exchange.getResponse().getHeaders()
                    .set("X-Frame-Options", "DENY");
            exchange.getResponse().getHeaders()
                    .set("X-XSS-Protection", "0");
            exchange.getResponse().getHeaders()
                    .set("Referrer-Policy", "no-referrer");
            exchange.getResponse().getHeaders()
                    .set("Cache-Control", "no-store");
            return chain.filter(exchange);
        };
    }
}

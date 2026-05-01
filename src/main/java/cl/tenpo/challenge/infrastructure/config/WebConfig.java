package cl.tenpo.challenge.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.config.ResourceHandlerRegistry;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.resource.LiteWebJarsResourceResolver;

/**
 * Registra el handler de WebJars para Spring Framework 7.
 * Spring Boot 4 ya no auto-registra este handler, por lo que /webjars/** devuelve vacío sin esto.
 * LiteWebJarsResourceResolver (reemplaza WebJarsResourceResolver en SF7) traduce rutas sin versión
 * (/webjars/swagger-ui/foo.js) a la ruta real con versión (/webjars/swagger-ui/5.18.2/foo.js).
 */
@Configuration
public class WebConfig implements WebFluxConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/")
                .resourceChain(false)
                .addResolver(new LiteWebJarsResourceResolver());
    }
}

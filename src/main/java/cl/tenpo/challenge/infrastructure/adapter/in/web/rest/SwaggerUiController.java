package cl.tenpo.challenge.infrastructure.adapter.in.web.rest;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Sirve Swagger UI en /swagger-ui.html usando los WebJars locales del classpath.
 * Reemplaza el handler de SpringDoc que falla con Spring Framework 7 (Spring Boot 4).
 */
@RestController
public class SwaggerUiController {

    private static final String HTML = """
            <!DOCTYPE html>
            <html lang="es">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Tenpo API — Swagger UI</title>
              <link rel="stylesheet" href="/webjars/swagger-ui/swagger-ui.css">
              <style>
                body { margin: 0; }
                #swagger-ui .topbar { display: none; }
              </style>
            </head>
            <body>
              <div id="swagger-ui"></div>
              <script src="/webjars/swagger-ui/swagger-ui-bundle.js"></script>
              <script src="/webjars/swagger-ui/swagger-ui-standalone-preset.js"></script>
              <script>
                window.onload = function() {
                  SwaggerUIBundle({
                    url: "/v3/api-docs",
                    dom_id: "#swagger-ui",
                    deepLinking: true,
                    presets: [
                      SwaggerUIBundle.presets.apis,
                      SwaggerUIStandalonePreset
                    ],
                    plugins: [SwaggerUIBundle.plugins.DownloadUrl],
                    layout: "StandaloneLayout",
                    tryItOutEnabled: true,
                    operationsSorter: "method",
                    tagsSorter: "alpha"
                  });
                };
              </script>
            </body>
            </html>
            """;

    @GetMapping(value = "/swagger-ui.html", produces = MediaType.TEXT_HTML_VALUE)
    public Mono<String> swaggerUi() {
        return Mono.just(HTML);
    }
}

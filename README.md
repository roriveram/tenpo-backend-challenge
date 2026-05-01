# Tenpo Backend Challenge

API REST reactiva para el challenge de Senior Backend Software Engineer en Tenpo.

**Stack:** Spring Boot 4.0.6 · Java 21 · WebFlux · R2DBC · PostgreSQL 16 · Docker

---

## Índice

1. [Requisitos](#requisitos)
2. [Arranque rápido con Docker](#arranque-rápido-con-docker)
3. [Arranque local (sin Docker)](#arranque-local-sin-docker)
4. [Ejecución de tests](#ejecución-de-tests)
5. [Endpoints de la API](#endpoints-de-la-api)
6. [Documentación interactiva (Swagger)](#documentación-interactiva-swagger)
7. [Colección Postman](#colección-postman)
8. [Observabilidad](#observabilidad)
9. [Decisiones técnicas](#decisiones-técnicas)
10. [Uso de IA](#uso-de-ia)

---

## Requisitos

| Herramienta | Versión mínima |
|-------------|---------------|
| Java (Temurin) | 21 |
| Maven Wrapper | incluido (`./mvnw`) |
| Docker + Docker Compose | 24+ |

No se necesita Maven ni PostgreSQL instalados en el host para correr con Docker.

---

## Arranque rápido con Docker

```bash
docker compose up
```

Este comando levanta tres servicios:

| Servicio | Puerto host | Descripción |
|----------|-------------|-------------|
| `db` | 5432 | PostgreSQL 16 (Alpine) |
| `percentage-mock` | 8081 | WireMock — simula el servicio externo de porcentaje |
| `app` | 8080 | La API Spring Boot |

La app espera a que la DB y el mock estén healthy antes de arrancar (healthchecks configurados).

La imagen está publicada en Docker Hub: `robertoriveradev/tenpo-challenge:1.0.0`

Para parar y limpiar:

```bash
docker compose down -v   # -v elimina el volumen de la BD
```

---

## Arranque local (sin Docker)

### 1. Levantar sólo PostgreSQL y el mock

```bash
docker compose up db percentage-mock
```

### 2. Configurar el perfil local

```bash
# application-local.yml espera PostgreSQL en localhost:5432
export SPRING_PROFILES_ACTIVE=local
```

### 3. Correr la aplicación

```bash
./mvnw spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

---

## Ejecución de tests

### Tests unitarios (sin Docker)

```bash
./mvnw test
```

Incluye 26 tests unitarios con cobertura JaCoCo ≥ 80% en capas de dominio y aplicación.

### Tests de integración (requiere Docker)

```bash
./mvnw verify
```

Levanta PostgreSQL 16 real vía TestContainers para 4 tests end-to-end. El total es 30 tests.

### Reporte de cobertura

Disponible en `target/site/jacoco/index.html` tras `./mvnw verify`.

---

## Endpoints de la API

### POST /api/v1/calculations

Calcula `(num1 + num2) + porcentaje_dinámico%`.

**Request**
```json
POST /api/v1/calculations
Content-Type: application/json

{"num1": 5.00, "num2": 5.00}
```

**Response 200**
```json
{
  "result": 11.00,
  "percentage": 10.0
}
```

**Errores**

| Código | Causa |
|--------|-------|
| 400 | `num1` o `num2` nulos o inválidos |
| 429 | Más de 3 requests/minuto por IP (ver headers `Retry-After`, `X-RateLimit-*`) |
| 503 | Servicio externo no disponible (agotados reintentos y caché expirada) |

**Respuesta 429 (RFC 7807 Problem Detail)**
```json
{
  "type": "https://tenpo.cl/errors/rate-limit-exceeded",
  "title": "Too Many Requests",
  "status": 429,
  "detail": "Has excedido el límite de 3 requests por minuto. Reintenta en 47 segundos.",
  "instance": "/api/v1/calculations",
  "timestamp": "2026-04-30T15:32:11Z",
  "retryAfterSeconds": 47
}
```

**Headers de rate limiting**
```
X-RateLimit-Limit: 3
X-RateLimit-Remaining: 0
Retry-After: 47
```

---

### GET /api/v1/history

Retorna el historial paginado de llamadas a la API.

**Request**
```
GET /api/v1/history?page=0&size=10
```

**Response 200**
```json
{
  "page": 0,
  "size": 10,
  "totalElements": 42,
  "totalPages": 5,
  "content": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "requestId": "a1b2c3d4-...",
      "endpoint": "POST /api/v1/calculations",
      "requestParams": "{\"num1\":5.0,\"num2\":5.0}",
      "responseBody": "{\"result\":11.0,\"percentage\":10.0}",
      "httpStatus": 200,
      "timestamp": "2026-04-30T15:30:00Z"
    }
  ]
}
```

**Parámetros**

| Parámetro | Tipo | Default | Descripción |
|-----------|------|---------|-------------|
| `page` | int | 0 | Número de página (base 0) |
| `size` | int | 10 | Elementos por página |

El historial se persiste **asincrónicamente** (fire-and-forget) para no añadir latencia a la respuesta principal.

---

### GET /actuator/health

```json
{"status": "UP"}
```

---

## Documentación interactiva (Swagger)

Con la aplicación corriendo:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

> **Nota técnica:** Spring Framework 7 eliminó el registro automático del handler de WebJars en WebFlux, lo que rompía el Swagger UI de SpringDoc (`ERR_EMPTY_RESPONSE`). La solución implementada usa un `@RestController` propio que sirve el HTML de Swagger UI, con un `WebFluxConfigurer` que registra `/webjars/**` usando `LiteWebJarsResourceResolver` (reemplazante de `WebJarsResourceResolver` en SF7). Ver [WebConfig.java](src/main/java/cl/tenpo/challenge/infrastructure/config/WebConfig.java) y [SwaggerUiController.java](src/main/java/cl/tenpo/challenge/infrastructure/adapter/in/web/rest/SwaggerUiController.java).

---

## Colección Postman

Importar desde `docs/postman/Tenpo-Challenge.postman_collection.json`.

La colección incluye requests pre-configurados para todos los endpoints y escenarios de error.

---

## Observabilidad

| Endpoint | Descripción |
|----------|-------------|
| `/actuator/health` | Liveness / Readiness |
| `/actuator/metrics` | Métricas Micrometer |
| `/actuator/prometheus` | Formato Prometheus para scraping |

**Trazabilidad distribuida:** cada request recibe un `X-Request-Id` (UUID). Si el cliente envía el header, se respeta; si no, se genera. El ID viaja en los logs, la respuesta HTTP y la columna `request_id` de la tabla `call_history`.

---

## Decisiones técnicas

### Arquitectura Hexagonal (Ports & Adapters)

```
domain/
  calculation/          ← Value Objects (CalculationResult, DynamicPercentage)
  history/              ← Entidad CallRecord, paginación
  shared/               ← Excepciones base, Clock

application/
  calculation/          ← CalculateService (orquestación)
  history/              ← QueryHistoryService, RecordCallService

infrastructure/
  adapter/in/web/       ← Controllers REST, Filtros, GlobalExceptionHandler, SwaggerUiController
  adapter/out/client/   ← HttpPercentageProvider (WebClient + Resilience4j)
  adapter/out/cache/    ← CaffeinePercentageCache
  adapter/out/persistence/ ← R2DBC repository (CallHistoryEntity con Persistable<UUID>)
  config/               ← ResilienceConfig, OpenApiConfig, WebConfig
```

El dominio y la aplicación no tienen dependencias de Spring ni de ningún framework. Los adapters dependen de las interfaces (puertos) del dominio.

### Stack 100% reactivo

Se eligió WebFlux + R2DBC en lugar de Spring MVC + JPA para alinearse con el stack actual del equipo (WebFlux para tarjeta de crédito). No se mezclan Virtual Threads: ambos paradigmas resuelven I/O-bound, pero mezclarlos confunde la narrativa técnica.

### Resiliencia del servicio externo de porcentaje

```
Request → Retry (3 intentos, 200ms backoff) → Circuit Breaker → TimeLimiter (2s)
                                                     ↓ falla
                                              Caché Caffeine (30 min TTL)
                                                     ↓ caché vacía
                                              HTTP 503 + ProblemDetail
```

El caché actúa como fallback: si el servicio externo está caído pero el porcentaje fue consultado antes de que expire el TTL, la operación se completa con el valor cacheado (degradación elegante).

### Rate limiting con Bucket4j (Token Bucket)

3 tokens por IP por minuto. La ventana es **greedy** (no fija): los tokens se recargan de forma continua, no en pulsos. Se eligió Bucket4j sobre Spring Cloud Gateway RateLimiter porque el proyecto no usa API Gateway.

### Historial asíncrono (fire-and-forget)

El historial se persiste en un hilo del pool `Schedulers.boundedElastic()` sin bloquear la respuesta al cliente. Esto reduce la latencia P99 del endpoint de cálculo a costa de eventual consistency en el historial (aceptable según los requisitos del challenge).

**Quirk de Spring Data R2DBC con IDs pre-generados:** `CallHistoryEntity` genera el UUID antes de llamar a `repository.save()`. Spring Data R2DBC detecta que `@Id` es non-null y llama `UPDATE` en lugar de `INSERT`, resultando en un no-op silencioso (el historial nunca se persiste). La solución es implementar `Persistable<UUID>` con `isNew()` retornando siempre `true`, forzando `INSERT` en todos los casos.

### Spring Boot 4 — migraciones desde 3.x

Spring Boot 4.0.6 introduce cambios importantes respecto a 3.x:

- **Jackson 3.x (`tools.jackson.*`):** paquetes distintos a Jackson 2.x (`com.fasterxml.jackson.*`). Las excepciones de serialización son unchecked.
- **`WebClient.Builder` eliminado como bean autoconfigured:** se construye directamente con `WebClient.builder()`.
- **`@WebFluxTest` eliminado:** se reemplaza con `WebTestClient.bindToController()` para controllers y `WebTestClient.bindToWebHandler()` para filtros.
- **WireMock 3.9.1 incompatible con Jetty 12:** WireMock bundlea Jetty 11; Spring Boot 4 gestiona Jetty 12. Se reemplazó en tests unitarios con `ExchangeFunction` mock y en tests de integración con Reactor Netty `HttpServer` (ya en classpath via WebFlux).
- **`WebJarsResourceResolver` renombrado a `LiteWebJarsResourceResolver`:** Spring Framework 7 reemplazó el resolver de WebJars (que usaba `webjars-locator-core`) por uno que usa `webjars-locator-lite`. El handler de WebJars ya no se auto-registra en WebFlux — requiere `WebFluxConfigurer` explícito.
- **Dockerfile ENTRYPOINT exec form obligatorio:** Alpine usa busybox `sh`; con un usuario sin shell (`/sbin/nologin`), la shell form (`["sh", "-c", "java ..."]`) resulta en exit code 255 silencioso. La exec form (`["java", "-flag", "-jar", "app.jar"]`) evita la shell intermedia.

---

## Uso de IA

Este proyecto fue desarrollado en colaboración con **Claude Opus 4.7** y **Claude Sonnet 4.6** (Anthropic) como asistente de código. Para auditoría del plan se utilizó Gemini 3 Flash (Google).

**Cómo se usó la IA:**

- **Diseño arquitectónico:** la IA sugirió la estructura hexagonal y los límites de cada capa. Todas las decisiones fueron revisadas y validadas por el candidato.
- **Generación de código:** los archivos Java, YAML y SQL fueron co-escritos con la IA, siempre bajo supervisión y ajuste del candidato.
- **Resolución de problemas de compatibilidad:** Spring Boot 4.0.6 es una versión muy reciente con breaking changes no documentados ampliamente. La IA ayudó a identificar y resolver incompatibilidades (Jackson 3.x, Jetty 11/12, `@WebFluxTest` eliminado).
- **Tests:** la IA generó los esqueletos de los tests; el candidato verificó que cubrían los casos de negocio correctos.
- **Documentación:** este README fue redactado con asistencia de la IA.

**Transparencia:** el candidato comprende completamente el código generado, puede explicar cada decisión técnica y modificar cualquier parte del sistema.

El uso de IA refleja cómo trabajan los equipos de ingeniería modernos: la IA acelera la productividad, el ingeniero aporta criterio, revisión y responsabilidad sobre el resultado.

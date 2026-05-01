-- ============================================================
-- Migración V1: Creación de la tabla call_history
-- Almacena el historial de todas las llamadas al API (CH-F3)
-- ============================================================

CREATE TABLE IF NOT EXISTS call_history (
    -- Identificador único del registro (UUID generado en la aplicación)
    id              UUID            PRIMARY KEY,

    -- Trace ID: corresponde al header X-Request-Id para trazabilidad distribuida
    request_id      VARCHAR(64)     NOT NULL,

    -- Momento exacto del request en UTC (con zona horaria)
    occurred_at     TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    -- Método HTTP: GET, POST, PUT, DELETE, etc.
    http_method     VARCHAR(10)     NOT NULL,

    -- Path del endpoint invocado (ej: /api/v1/calculations)
    endpoint        VARCHAR(255)    NOT NULL,

    -- Parámetros de query serializados como texto (ej: "num1=5&num2=5")
    query_params    TEXT,

    -- Body del request truncado a 4 KB para prevenir agotamiento de memoria
    request_body    TEXT,

    -- Código de respuesta HTTP (200, 400, 429, 500, etc.)
    response_status INTEGER,

    -- Body de la respuesta truncado a 4 KB
    response_body   TEXT,

    -- Mensaje de error en caso de falla (nullable si fue exitoso)
    error_message   TEXT,

    -- Duración total del request en milisegundos
    duration_ms     BIGINT
);

-- Índice para paginación ordenada por fecha (DESC) — patrón más común de consulta
CREATE INDEX IF NOT EXISTS idx_call_history_occurred_at_desc
    ON call_history (occurred_at DESC);

-- Índice para búsqueda por Trace ID (trazabilidad distribuida)
CREATE INDEX IF NOT EXISTS idx_call_history_request_id
    ON call_history (request_id);

-- Índice para filtrado por endpoint (útil para análisis de uso)
CREATE INDEX IF NOT EXISTS idx_call_history_endpoint
    ON call_history (endpoint);

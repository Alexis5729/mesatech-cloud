-- EP3: resultado independiente del RDS Catalogo; eventId es idempotente.
CREATE TABLE IF NOT EXISTS revision_prioridades (
    event_id UUID PRIMARY KEY,
    prioridad_id BIGINT NOT NULL,
    nombre_anterior VARCHAR(50) NOT NULL,
    nombre_nuevo VARCHAR(50) NOT NULL,
    resultado_revision VARCHAR(30) NOT NULL
        CHECK (resultado_revision IN ('REQUIERE_REVISION', 'SOLO_CORRECCION_FORMATO')),
    fecha_evento TIMESTAMPTZ NOT NULL,
    fecha_procesamiento TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_revision_prioridades_prioridad
    ON revision_prioridades (prioridad_id, fecha_evento);

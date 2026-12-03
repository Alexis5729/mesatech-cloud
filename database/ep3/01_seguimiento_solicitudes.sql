
-- MesaTech Cloud - EP3
-- RDS propietario: Solicitudes
-- Seguimiento de solicitudes creadas mediante Kafka

CREATE TABLE IF NOT EXISTS seguimiento_solicitudes (

    event_id UUID PRIMARY KEY,

    solicitud_id BIGINT NOT NULL,

    prioridad_id BIGINT NOT NULL,

    nivel_prioridad INTEGER NOT NULL,

    tipo_atencion VARCHAR(20) NOT NULL,

    fecha_evento TIMESTAMPTZ NOT NULL,

    fecha_procesamiento TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_seguimiento_solicitud
        FOREIGN KEY (solicitud_id)
        REFERENCES solicitudes(id),

    CONSTRAINT chk_nivel_prioridad
        CHECK (nivel_prioridad > 0),

    CONSTRAINT chk_tipo_atencion
        CHECK (tipo_atencion IN ('PREFERENTE', 'NORMAL'))
);

CREATE INDEX IF NOT EXISTS idx_seguimiento_solicitud
    ON seguimiento_solicitudes (solicitud_id);

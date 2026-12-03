-- MesaTech Cloud EP3 - RDS propietario: Solicitudes
-- Auditoria del efecto de los eventos Kafka solicitud.estado.cambiado.
CREATE TABLE IF NOT EXISTS historial_estado_solicitudes (
    event_id UUID PRIMARY KEY,
    solicitud_id BIGINT NOT NULL REFERENCES solicitudes(id),
    estado_anterior VARCHAR(30) NOT NULL,
    estado_nuevo VARCHAR(30) NOT NULL,
    resultado_atencion VARCHAR(25) NOT NULL,
    fecha_evento TIMESTAMPTZ NOT NULL,
    fecha_procesamiento TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_resultado_atencion CHECK
        (resultado_atencion IN ('FUERA_DE_ATENCION', 'EN_SEGUIMIENTO'))
);
CREATE INDEX IF NOT EXISTS idx_historial_estado_solicitud
    ON historial_estado_solicitudes(solicitud_id);

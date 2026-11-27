
package cl.mesatech.solicitudes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Resultado del seguimiento de una solicitud creada.
 * MesaTech Cloud - EP3.
 *
 * Los registros se almacenan en la RDS de Solicitudes.
 */
@Entity
@Table(name = "seguimiento_solicitudes")
public class SeguimientoSolicitud {

    public enum TipoAtencion {
        PREFERENTE,
        NORMAL
    }

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Column(name = "prioridad_id", nullable = false)
    private Long prioridadId;

    @Column(name = "nivel_prioridad", nullable = false)
    private Integer nivelPrioridad;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_atencion", nullable = false, length = 20)
    private TipoAtencion tipoAtencion;

    @Column(name = "fecha_evento", nullable = false)
    private OffsetDateTime fechaEvento;

    @Column(name = "fecha_procesamiento", nullable = false)
    private OffsetDateTime fechaProcesamiento;

    protected SeguimientoSolicitud() {
        // Constructor requerido por JPA.
    }

    public SeguimientoSolicitud(
            UUID eventId,
            Long solicitudId,
            Long prioridadId,
            Integer nivelPrioridad,
            TipoAtencion tipoAtencion,
            OffsetDateTime fechaEvento) {

        this.eventId = eventId;
        this.solicitudId = solicitudId;
        this.prioridadId = prioridadId;
        this.nivelPrioridad = nivelPrioridad;
        this.tipoAtencion = tipoAtencion;
        this.fechaEvento = fechaEvento;
    }

    @PrePersist
    void completarFechaProcesamiento() {
        if (fechaProcesamiento == null) {
            fechaProcesamiento = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    public UUID getEventId() {
        return eventId;
    }

    public Long getSolicitudId() {
        return solicitudId;
    }

    public Long getPrioridadId() {
        return prioridadId;
    }

    public Integer getNivelPrioridad() {
        return nivelPrioridad;
    }

    public TipoAtencion getTipoAtencion() {
        return tipoAtencion;
    }

    public OffsetDateTime getFechaEvento() {
        return fechaEvento;
    }

    public OffsetDateTime getFechaProcesamiento() {
        return fechaProcesamiento;
    }
}

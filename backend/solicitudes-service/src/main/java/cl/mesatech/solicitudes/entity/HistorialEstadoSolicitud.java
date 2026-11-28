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

/** Efecto de negocio del evento Kafka de cambio de estado, en RDS Solicitudes. */
@Entity
@Table(name = "historial_estado_solicitudes")
public class HistorialEstadoSolicitud {

    public enum ResultadoAtencion { FUERA_DE_ATENCION, EN_SEGUIMIENTO }

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "solicitud_id", nullable = false)
    private Long solicitudId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", nullable = false, length = 30)
    private EstadoSolicitud estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 30)
    private EstadoSolicitud estadoNuevo;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultado_atencion", nullable = false, length = 25)
    private ResultadoAtencion resultadoAtencion;

    @Column(name = "fecha_evento", nullable = false)
    private OffsetDateTime fechaEvento;

    @Column(name = "fecha_procesamiento", nullable = false)
    private OffsetDateTime fechaProcesamiento;

    protected HistorialEstadoSolicitud() { }

    public HistorialEstadoSolicitud(UUID eventId, Long solicitudId,
            EstadoSolicitud estadoAnterior, EstadoSolicitud estadoNuevo,
            ResultadoAtencion resultadoAtencion, OffsetDateTime fechaEvento) {
        this.eventId = eventId;
        this.solicitudId = solicitudId;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.resultadoAtencion = resultadoAtencion;
        this.fechaEvento = fechaEvento;
    }

    @PrePersist
    void inicializarFecha() {
        if (fechaProcesamiento == null) {
            fechaProcesamiento = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    public UUID getEventId() { return eventId; }
    public Long getSolicitudId() { return solicitudId; }
    public EstadoSolicitud getEstadoAnterior() { return estadoAnterior; }
    public EstadoSolicitud getEstadoNuevo() { return estadoNuevo; }
    public ResultadoAtencion getResultadoAtencion() { return resultadoAtencion; }
    public OffsetDateTime getFechaEvento() { return fechaEvento; }
    public OffsetDateTime getFechaProcesamiento() { return fechaProcesamiento; }
}

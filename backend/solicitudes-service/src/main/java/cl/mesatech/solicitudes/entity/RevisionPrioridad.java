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

@Entity
@Table(name = "revision_prioridades")
public class RevisionPrioridad {
    public enum Resultado { REQUIERE_REVISION, SOLO_CORRECCION_FORMATO }

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;
    @Column(name = "prioridad_id", nullable = false)
    private Long prioridadId;
    @Column(name = "nombre_anterior", nullable = false, length = 50)
    private String nombreAnterior;
    @Column(name = "nombre_nuevo", nullable = false, length = 50)
    private String nombreNuevo;
    @Enumerated(EnumType.STRING)
    @Column(name = "resultado_revision", nullable = false, length = 30)
    private Resultado resultadoRevision;
    @Column(name = "fecha_evento", nullable = false)
    private OffsetDateTime fechaEvento;
    @Column(name = "fecha_procesamiento", nullable = false)
    private OffsetDateTime fechaProcesamiento;

    protected RevisionPrioridad() { }

    public RevisionPrioridad(UUID eventId, Long prioridadId, String nombreAnterior,
                            String nombreNuevo, Resultado resultadoRevision, OffsetDateTime fechaEvento) {
        this.eventId = eventId;
        this.prioridadId = prioridadId;
        this.nombreAnterior = nombreAnterior;
        this.nombreNuevo = nombreNuevo;
        this.resultadoRevision = resultadoRevision;
        this.fechaEvento = fechaEvento;
    }

    @PrePersist
    void fecha() {
        if (fechaProcesamiento == null) fechaProcesamiento = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getEventId() { return eventId; }
    public Long getPrioridadId() { return prioridadId; }
    public String getNombreAnterior() { return nombreAnterior; }
    public String getNombreNuevo() { return nombreNuevo; }
    public Resultado getResultadoRevision() { return resultadoRevision; }
}

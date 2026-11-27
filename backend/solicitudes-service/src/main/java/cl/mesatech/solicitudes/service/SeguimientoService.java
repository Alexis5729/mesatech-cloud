
package cl.mesatech.solicitudes.service;

import cl.mesatech.solicitudes.entity.SeguimientoSolicitud;
import cl.mesatech.solicitudes.entity.SeguimientoSolicitud.TipoAtencion;
import cl.mesatech.solicitudes.kafka.dto.SolicitudCreadaEvent;
import cl.mesatech.solicitudes.repository.SeguimientoSolicitudRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Aplica la regla de seguimiento de solicitudes creadas.
 * MesaTech Cloud - EP3.
 */
@Service
public class SeguimientoService {

    private final SeguimientoSolicitudRepository repository;
    private final int nivelAtencionPreferente;

    public SeguimientoService(
            SeguimientoSolicitudRepository repository,
            @Value("${app.kafka.reglas.nivel-atencion-preferente}")
            int nivelAtencionPreferente) {

        if (nivelAtencionPreferente <= 0) {
            throw new IllegalArgumentException(
                    "El nivel de atención preferente debe ser positivo"
            );
        }

        this.repository = repository;
        this.nivelAtencionPreferente = nivelAtencionPreferente;
    }

    /**
     * Procesa un evento y evita volver a guardar el mismo eventId.
     */
    @Transactional
    public ResultadoSeguimiento procesar(SolicitudCreadaEvent evento) {

        Optional<SeguimientoSolicitud> existente =
                repository.findById(evento.eventId());

        if (existente.isPresent()) {
            return new ResultadoSeguimiento(
                    true,
                    existente.get().getTipoAtencion()
            );
        }

        TipoAtencion tipoAtencion =
                evento.nivelPrioridad() >= nivelAtencionPreferente
                        ? TipoAtencion.PREFERENTE
                        : TipoAtencion.NORMAL;

        SeguimientoSolicitud seguimiento =
                new SeguimientoSolicitud(
                        evento.eventId(),
                        evento.solicitudId(),
                        evento.prioridadId(),
                        evento.nivelPrioridad(),
                        tipoAtencion,
                        evento.fechaEvento().atOffset(ZoneOffset.UTC)
                );

        repository.saveAndFlush(seguimiento);

        return new ResultadoSeguimiento(false, tipoAtencion);
    }

    /**
     * Indica el resultado de la operación al listener Kafka.
     */
    public record ResultadoSeguimiento(
            boolean duplicado,
            TipoAtencion tipoAtencion
    ) {
    }
}

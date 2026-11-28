package cl.mesatech.solicitudes.service;

import cl.mesatech.solicitudes.entity.EstadoSolicitud;
import cl.mesatech.solicitudes.entity.HistorialEstadoSolicitud;
import cl.mesatech.solicitudes.entity.HistorialEstadoSolicitud.ResultadoAtencion;
import cl.mesatech.solicitudes.kafka.dto.SolicitudEstadoCambiadoEvent;
import cl.mesatech.solicitudes.repository.HistorialEstadoSolicitudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;

@Service
public class HistorialEstadoService {
    private final HistorialEstadoSolicitudRepository repository;

    public HistorialEstadoService(HistorialEstadoSolicitudRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ResultadoHistorial procesar(SolicitudEstadoCambiadoEvent evento) {
        var existente = repository.findById(evento.eventId());
        if (existente.isPresent()) {
            return new ResultadoHistorial(true, existente.get().getResultadoAtencion());
        }

        if (!evento.estadoAnterior().puedeCambiarA(evento.estadoNuevo())) {
            throw new IllegalArgumentException("Transicion invalida: estadoAnterior="
                    + evento.estadoAnterior() + ", estadoNuevo=" + evento.estadoNuevo());
        }

        EstadoSolicitud nuevo = evento.estadoNuevo();
        ResultadoAtencion resultado = (nuevo == EstadoSolicitud.RESUELTA || nuevo == EstadoSolicitud.CERRADA)
                ? ResultadoAtencion.FUERA_DE_ATENCION
                : ResultadoAtencion.EN_SEGUIMIENTO;

        repository.saveAndFlush(new HistorialEstadoSolicitud(
                evento.eventId(), evento.solicitudId(),
                evento.estadoAnterior(), evento.estadoNuevo(), resultado,
                evento.fechaEvento().atOffset(ZoneOffset.UTC)));

        return new ResultadoHistorial(false, resultado);
    }

    public record ResultadoHistorial(boolean duplicado, ResultadoAtencion resultadoAtencion) {}
}

package cl.mesatech.solicitudes.kafka.dto;

import cl.mesatech.solicitudes.entity.EstadoSolicitud;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.UUID;

/** Contrato del evento de transicion de estado: no incluye datos personales. */
public record SolicitudEstadoCambiadoEvent(
        @NotNull(message = "eventId es obligatorio") UUID eventId,
        @NotBlank(message = "tipoEvento es obligatorio")
        @Pattern(regexp = "solicitud\\.estado\\.cambiado", message = "tipoEvento debe ser solicitud.estado.cambiado")
        String tipoEvento,
        @NotNull(message = "fechaEvento es obligatoria") Instant fechaEvento,
        @NotNull(message = "solicitudId es obligatorio")
        @Positive(message = "solicitudId debe ser positivo") Long solicitudId,
        @NotNull(message = "estadoAnterior es obligatorio") EstadoSolicitud estadoAnterior,
        @NotNull(message = "estadoNuevo es obligatorio") EstadoSolicitud estadoNuevo
) {}

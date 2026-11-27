package cl.mesatech.solicitudes.kafka.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.UUID;

/**
 * Contrato del evento generado al crear una solicitud.
 * MesaTech Cloud - EP3.
 */
public record SolicitudCreadaEvent(

        @NotNull(message = "eventId es obligatorio")
        UUID eventId,

        @NotBlank(message = "tipoEvento es obligatorio")
        @Pattern(
                regexp = "solicitud\\.creada",
                message = "tipoEvento debe ser solicitud.creada"
        )
        String tipoEvento,

        @NotNull(message = "fechaEvento es obligatoria")
        Instant fechaEvento,

        @NotNull(message = "solicitudId es obligatorio")
        @Positive(message = "solicitudId debe ser positivo")
        Long solicitudId,

        @NotNull(message = "categoriaId es obligatorio")
        @Positive(message = "categoriaId debe ser positivo")
        Long categoriaId,

        @NotNull(message = "prioridadId es obligatorio")
        @Positive(message = "prioridadId debe ser positivo")
        Long prioridadId,

        @NotNull(message = "nivelPrioridad es obligatorio")
        @Positive(message = "nivelPrioridad debe ser positivo")
        Integer nivelPrioridad

) {
}

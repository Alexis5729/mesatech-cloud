package cl.mesatech.solicitudes.kafka.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Contrato EP3 compartido por JSON; DTO independiente del RDS de Catalogo. */
public record PrioridadNombreCambiadoEvent(
        @NotNull UUID eventId,
        @NotBlank @Pattern(regexp = "prioridad\\.nombre\\.cambiado") String tipoEvento,
        @NotNull Instant fechaEvento,
        @NotNull @Positive Long prioridadId,
        @NotBlank @Size(max = 50) String nombreAnterior,
        @NotBlank @Size(max = 50) String nombreNuevo
) {}

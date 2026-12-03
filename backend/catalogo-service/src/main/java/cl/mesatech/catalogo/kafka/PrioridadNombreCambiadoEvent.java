package cl.mesatech.catalogo.kafka;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Contrato publico EP3: no contiene datos personales ni tokens. */
public record PrioridadNombreCambiadoEvent(
        @NotNull UUID eventId,
        @NotBlank @Pattern(regexp = "prioridad\\.nombre\\.cambiado") String tipoEvento,
        @NotNull Instant fechaEvento,
        @NotNull @Positive Long prioridadId,
        @NotBlank @Size(max = 50) String nombreAnterior,
        @NotBlank @Size(max = 50) String nombreNuevo
) {}


package cl.mesatech.solicitudes.kafka.consumer;

import cl.mesatech.solicitudes.kafka.dto.SolicitudCreadaEvent;
import cl.mesatech.solicitudes.service.SeguimientoService;
import cl.mesatech.solicitudes.service.SeguimientoService.ResultadoSeguimiento;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Consumidor Kafka de solicitudes creadas.
 * MesaTech Cloud - EP3.
 *
 * Responsabilidades:
 * - Recibir un DTO tipado.
 * - Validar el payload.
 * - Comprobar la afinidad de la key.
 * - Delegar la regla de negocio al Service.
 * - Registrar la trazabilidad de cada evento.
 */
@Service
public class SolicitudCreadaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(SolicitudCreadaConsumer.class);

    private final SeguimientoService seguimientoService;
    private final String serviceName;
    private final String groupId;

    public SolicitudCreadaConsumer(
            SeguimientoService seguimientoService,
            @Value("${spring.application.name}") String serviceName,
            @Value("${app.kafka.groups.solicitudes-creadas}") String groupId) {

        this.seguimientoService = seguimientoService;
        this.serviceName = serviceName;
        this.groupId = groupId;
    }

    @KafkaListener(
            id = "solicitudCreadaListener",
            topics = "${app.kafka.topics.solicitudes-creadas}",
            groupId = "${app.kafka.groups.solicitudes-creadas}"
    )
    public void recibir(

            @Valid @Payload SolicitudCreadaEvent evento,

            @Header(KafkaHeaders.RECEIVED_TOPIC)
            String topic,

            @Header(KafkaHeaders.RECEIVED_PARTITION)
            int partition,

            @Header(KafkaHeaders.OFFSET)
            long offset,

            @Header(
                    name = KafkaHeaders.RECEIVED_KEY,
                    required = false
            )
            String key) {

        String expectedKey = evento.solicitudId().toString();

        if (!expectedKey.equals(key)) {

            log.warn(
                    "fechaUtc={} servicio={} grupo={} topic={} " +
                    "partition={} offset={} key={} eventId={} " +
                    "resultado=RECHAZADO campo=key motivo=KEY_NO_COINCIDE",
                    Instant.now(),
                    serviceName,
                    groupId,
                    topic,
                    partition,
                    offset,
                    key,
                    evento.eventId()
            );

            throw new IllegalArgumentException(
                    "La key Kafka no coincide con solicitudId"
            );
        }

        try {

            ResultadoSeguimiento resultado =
                    seguimientoService.procesar(evento);

            String estado = resultado.duplicado()
                    ? "DUPLICADO"
                    : "PROCESADO";

            log.info(
                    "fechaUtc={} servicio={} grupo={} topic={} " +
                    "partition={} offset={} key={} eventId={} " +
                    "resultado={} tipoAtencion={}",
                    Instant.now(),
                    serviceName,
                    groupId,
                    topic,
                    partition,
                    offset,
                    key,
                    evento.eventId(),
                    estado,
                    resultado.tipoAtencion()
            );

        } catch (RuntimeException error) {

            log.error(
                    "fechaUtc={} servicio={} grupo={} topic={} " +
                    "partition={} offset={} key={} eventId={} " +
                    "resultado=ERROR_PROCESAMIENTO",
                    Instant.now(),
                    serviceName,
                    groupId,
                    topic,
                    partition,
                    offset,
                    key,
                    evento.eventId(),
                    error
            );

            throw error;
        }
    }
}

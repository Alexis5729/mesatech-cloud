package cl.mesatech.solicitudes.kafka.consumer;

import cl.mesatech.solicitudes.kafka.dto.PrioridadNombreCambiadoEvent;
import cl.mesatech.solicitudes.service.RevisionPrioridadService;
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

@Service
public class PrioridadNombreCambiadoConsumer {
    private static final Logger log = LoggerFactory.getLogger(PrioridadNombreCambiadoConsumer.class);
    private final RevisionPrioridadService revisiones;
    private final String serviceName;
    private final String groupId;

    public PrioridadNombreCambiadoConsumer(
            RevisionPrioridadService revisiones,
            @Value("${spring.application.name}") String serviceName,
            @Value("${app.kafka.groups.prioridades-nombres}") String groupId) {
        this.revisiones = revisiones;
        this.serviceName = serviceName;
        this.groupId = groupId;
    }

    @KafkaListener(id = "prioridadNombreCambiadoListener",
            topics = "${app.kafka.topics.prioridades-nombres}",
            groupId = "${app.kafka.groups.prioridades-nombres}")
    public void recibir(
            @Valid @Payload PrioridadNombreCambiadoEvent evento,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset,
            @Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key) {

        if (!evento.prioridadId().toString().equals(key)) {
            log.warn("fechaUtc={} servicio={} grupo={} topic={} partition={} offset={} key={} "
                            + "eventId={} resultado=RECHAZADO campo=key motivo=KEY_NO_COINCIDE",
                    Instant.now(), serviceName, groupId, topic, partition, offset, key, evento.eventId());
            throw new IllegalArgumentException("La key Kafka no coincide con prioridadId");
        }

        try {
            var revision = revisiones.procesar(evento);
            log.info("fechaUtc={} servicio={} grupo={} topic={} partition={} offset={} key={} "
                            + "eventId={} resultado={} resultadoRevision={}",
                    Instant.now(), serviceName, groupId, topic, partition, offset, key,
                    evento.eventId(), revision.duplicado() ? "DUPLICADO" : "PROCESADO",
                    revision.resultadoRevision());
        } catch (RuntimeException ex) {
            log.error("fechaUtc={} servicio={} grupo={} topic={} partition={} offset={} key={} "
                            + "eventId={} resultado=ERROR_PROCESAMIENTO",
                    Instant.now(), serviceName, groupId, topic, partition, offset, key, evento.eventId(), ex);
            throw ex;
        }
    }
}

package cl.mesatech.solicitudes.kafka.consumer;

import cl.mesatech.solicitudes.kafka.dto.SolicitudEstadoCambiadoEvent;
import cl.mesatech.solicitudes.service.HistorialEstadoService;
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
public class SolicitudEstadoCambiadoConsumer {
    private static final Logger log = LoggerFactory.getLogger(SolicitudEstadoCambiadoConsumer.class);
    private final HistorialEstadoService historialEstadoService;
    private final String serviceName;
    private final String groupId;

    public SolicitudEstadoCambiadoConsumer(
            HistorialEstadoService historialEstadoService,
            @Value("${spring.application.name}") String serviceName,
            @Value("${app.kafka.groups.solicitudes-estados}") String groupId) {
        this.historialEstadoService = historialEstadoService;
        this.serviceName = serviceName;
        this.groupId = groupId;
    }

    @KafkaListener(id = "solicitudEstadoCambiadoListener",
            topics = "${app.kafka.topics.solicitudes-estados}",
            groupId = "${app.kafka.groups.solicitudes-estados}")
    public void recibir(
            @Valid @Payload SolicitudEstadoCambiadoEvent evento,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset,
            @Header(name = KafkaHeaders.RECEIVED_KEY, required = false) String key) {

        if (!evento.solicitudId().toString().equals(key)) {
            log.warn("fechaUtc={} servicio={} grupo={} topic={} partition={} offset={} key={} " +
                            "eventId={} resultado=RECHAZADO campo=key motivo=KEY_NO_COINCIDE",
                    Instant.now(), serviceName, groupId, topic, partition, offset, key, evento.eventId());
            throw new IllegalArgumentException("La key Kafka no coincide con solicitudId");
        }
        try {
            var resultado = historialEstadoService.procesar(evento);
            log.info("fechaUtc={} servicio={} grupo={} topic={} partition={} offset={} key={} " +
                            "eventId={} resultado={} estadoAnterior={} estadoNuevo={} resultadoAtencion={}",
                    Instant.now(), serviceName, groupId, topic, partition, offset, key, evento.eventId(),
                    resultado.duplicado() ? "DUPLICADO" : "PROCESADO",
                    evento.estadoAnterior(), evento.estadoNuevo(), resultado.resultadoAtencion());
        } catch (RuntimeException error) {
            log.error("fechaUtc={} servicio={} grupo={} topic={} partition={} offset={} key={} " +
                            "eventId={} resultado=ERROR_PROCESAMIENTO",
                    Instant.now(), serviceName, groupId, topic, partition, offset, key, evento.eventId(), error);
            throw error;
        }
    }
}

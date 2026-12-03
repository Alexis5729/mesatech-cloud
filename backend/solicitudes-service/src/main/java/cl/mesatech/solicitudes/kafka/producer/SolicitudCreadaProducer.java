
package cl.mesatech.solicitudes.kafka.producer;

import cl.mesatech.solicitudes.kafka.dto.SolicitudCreadaEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Publicador Kafka para solicitudes creadas.
 * MesaTech Cloud - EP3.
 */
@Service
public class SolicitudCreadaProducer {

    private static final Logger log =
            LoggerFactory.getLogger(SolicitudCreadaProducer.class);

    private final KafkaTemplate<String, SolicitudCreadaEvent> kafkaTemplate;
    private final String topic;

    public SolicitudCreadaProducer(
            KafkaTemplate<String, SolicitudCreadaEvent> kafkaTemplate,
            @Value("${app.kafka.topics.solicitudes-creadas}") String topic) {

        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    public CompletableFuture<SendResult<String, SolicitudCreadaEvent>> publicar(
            SolicitudCreadaEvent evento) {

        String key = evento.solicitudId().toString();

        return kafkaTemplate.send(topic, key, evento)
                .whenComplete((resultado, error) -> {

                    if (error != null) {
                        log.error(
                                "KAFKA_PUBLICACION_FALLIDA eventId={} topic={} key={}",
                                evento.eventId(),
                                topic,
                                key,
                                error
                        );
                        return;
                    }

                    var metadata = resultado.getRecordMetadata();

                    log.info(
                            "KAFKA_PUBLICACION_CONFIRMADA eventId={} topic={} partition={} offset={} key={}",
                            evento.eventId(),
                            metadata.topic(),
                            metadata.partition(),
                            metadata.offset(),
                            key
                    );
                });
    }
}

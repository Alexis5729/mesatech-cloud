package cl.mesatech.catalogo.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class PrioridadNombreCambiadoProducer {
    private static final Logger log = LoggerFactory.getLogger(PrioridadNombreCambiadoProducer.class);
    private final KafkaTemplate<String, PrioridadNombreCambiadoEvent> template;
    private final String topic;
    private final boolean enabled;

    public PrioridadNombreCambiadoProducer(
            KafkaTemplate<String, PrioridadNombreCambiadoEvent> template,
            @Value("${app.kafka.topics.prioridades-nombres}") String topic,
            @Value("${app.kafka.producer.enabled:true}") boolean enabled) {
        this.template = template;
        this.topic = topic;
        this.enabled = enabled;
    }

    /** Se invoca luego del commit; misma prioridadId implica la misma key. */
    public void publicar(PrioridadNombreCambiadoEvent evento) {
        if (!enabled) { return; } // Solo deshabilitado por application-test.yml.
        String key = evento.prioridadId().toString();
        template.send(topic, key, evento).whenComplete((resultado, error) -> {
            if (error != null) {
                log.error("KAFKA_PUBLICACION_FALLIDA eventId={} topic={} key={}",
                        evento.eventId(), topic, key, error);
            } else {
                var meta = resultado.getRecordMetadata();
                log.info("KAFKA_PUBLICACION_CONFIRMADA eventId={} topic={} partition={} offset={} key={}",
                        evento.eventId(), meta.topic(), meta.partition(), meta.offset(), key);
            }
        });
    }
}

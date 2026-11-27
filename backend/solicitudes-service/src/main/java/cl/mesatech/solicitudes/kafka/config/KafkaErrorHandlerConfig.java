
package cl.mesatech.solicitudes.kafka.config;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringSerializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.KafkaUtils;

import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Manejo de errores Kafka - MesaTech Cloud EP3.
 *
 * Eventos invalidos: sin reintentos innecesarios.
 * Errores transitorios: dos reintentos.
 * Fallos recuperados: publicacion en el topico DLT.
 */
@Configuration
public class KafkaErrorHandlerConfig implements DisposableBean {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaErrorHandlerConfig.class);

    private static final Pattern EVENT_ID_PATTERN =
            Pattern.compile("\"eventId\"\\s*:\\s*\"([^\"]+)\"");

    private DefaultKafkaProducerFactory<String, String> dltProducerFactory;

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
            @Value("${app.kafka.topics.eventos-invalidos}") String dltTopic,
            @Value("${spring.application.name:solicitudes-service}") String serviceName) {

        // Productor exclusivo para el DLT.
        // Conserva el JSON original como texto.
        Map<String, Object> props = new HashMap<>();

        props.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        props.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        props.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        props.put(ProducerConfig.ACKS_CONFIG, "all");
        props.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);

        dltProducerFactory =
                new DefaultKafkaProducerFactory<>(props);

        KafkaTemplate<String, String> dltTemplate =
                new KafkaTemplate<>(dltProducerFactory);

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        dltTemplate,
                        (record, error) ->
                                new TopicPartition(
                                        dltTopic,
                                        record.partition()
                                )
                );

        // Si falla el envio al DLT, la recuperacion no
        // debe considerarse exitosa.
        recoverer.setFailIfSendResultIsError(true);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(
                        (record, error) -> {

                            String grupo = KafkaUtils.getConsumerGroupId();

                            String campo = "payload";
                            String motivo = error.getClass().getSimpleName();

                            Throwable causa = error;

                            while (causa != null) {

                                if (causa instanceof MethodArgumentNotValidException validacion) {

                                    var fieldError =
                                            validacion.getBindingResult()
                                                    .getFieldError();

                                    if (fieldError != null) {
                                        campo = fieldError.getField();
                                        motivo = fieldError.getDefaultMessage();
                                    }

                                    break;
                                }

                                causa = causa.getCause();
                            }

                            String eventId = "NO_DISPONIBLE";

                            if (record.value() instanceof String json) {
                                Matcher matcher =
                                        EVENT_ID_PATTERN.matcher(json);

                                if (matcher.find()) {
                                    eventId = matcher.group(1);
                                }
                            }

                            // Primero confirmar el envio.
                            // Si falla, se lanza una excepcion.
                            recoverer.accept(record, error);

                            log.warn(
                                    "fechaUtc={} servicio={} grupo={} " +
                                    "topic={} partition={} offset={} " +
                                    "key={} eventId={} resultado=ENVIADO_DLT " +
                                    "destino={} campo={} motivo={}",
                                    Instant.now(),
                                    serviceName,
                                    grupo,
                                    record.topic(),
                                    record.partition(),
                                    record.offset(),
                                    record.key(),
                                    eventId,
                                    dltTopic,
                                    campo,
                                    motivo
                            );
                        },
                        new FixedBackOff(1000L, 2L)
                );

        // La key incorrecta y las validaciones de campos
        // son errores de datos, no fallos transitorios.
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class,
                MethodArgumentNotValidException.class
        );

        return errorHandler;
    }

    @Override
    public void destroy() {
        if (dltProducerFactory != null) {
            dltProducerFactory.destroy();
        }
    }
}

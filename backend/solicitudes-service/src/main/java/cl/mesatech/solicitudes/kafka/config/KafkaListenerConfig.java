
package cl.mesatech.solicitudes.kafka.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistrar;
import org.springframework.kafka.support.converter.JacksonJsonMessageConverter;

import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/**
 * Configuracion para consumidores Kafka.
 *
 * MesaTech Cloud - EP3.
 *
 * Permite:
 * - Convertir mensajes JSON a DTO tipados.
 * - Validar los DTO mediante Jakarta Bean Validation.
 * - Mantener las reglas de negocio fuera del listener.
 */
@Configuration
@EnableKafka
public class KafkaListenerConfig implements KafkaListenerConfigurer {

    private final LocalValidatorFactoryBean validator;

    public KafkaListenerConfig(LocalValidatorFactoryBean validator) {
        this.validator = validator;
    }

    /**
     * Convierte los mensajes JSON al DTO esperado por cada listener.
     */
    @Bean
    public JacksonJsonMessageConverter kafkaJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    /**
     * Habilita la validacion de los DTO en los Kafka listeners.
     */
    @Override
    public void configureKafkaListeners(
            KafkaListenerEndpointRegistrar registrar) {

        registrar.setValidator(validator);
    }
}

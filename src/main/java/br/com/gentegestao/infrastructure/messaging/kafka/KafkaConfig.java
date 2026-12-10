package br.com.gentegestao.infrastructure.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Tópicos e tratamento de erro do consumo: 3 tentativas (1 + 2 retries, 1 s entre elas)
 * e depois envio para {@code <tópico>.DLT} (spec §6.4).
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.messaging.type", havingValue = "kafka")
public class KafkaConfig {

    /** Sufixo do tópico de dead letter. */
    public static final String DLT_SUFFIX = ".DLT";

    /**
     * @param topic      nome do tópico
     * @param partitions partições
     * @param replicas   fator de replicação
     * @return tópico de eventos de colaborador
     */
    @Bean
    NewTopic employeeEventsTopic(@Value("${app.messaging.topic}") String topic,
                                 @Value("${app.messaging.partitions:3}") int partitions,
                                 @Value("${app.messaging.replicas:1}") int replicas) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build();
    }

    /**
     * @param topic      nome do tópico principal
     * @param partitions partições (iguais às do principal, para manter a partição no DLT)
     * @param replicas   fator de replicação
     * @return tópico de dead letter
     */
    @Bean
    NewTopic employeeEventsDeadLetterTopic(@Value("${app.messaging.topic}") String topic,
                                           @Value("${app.messaging.partitions:3}") int partitions,
                                           @Value("${app.messaging.replicas:1}") int replicas) {
        return TopicBuilder.name(topic + DLT_SUFFIX).partitions(partitions).replicas(replicas).build();
    }

    /**
     * @param kafka template usado para publicar no DLT
     * @return tratador de erro aplicado aos listeners
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafka,
                (record, exception) -> new TopicPartition(record.topic() + DLT_SUFFIX, record.partition()));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
    }
}

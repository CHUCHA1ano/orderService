package com.innowise.orderservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * The topic is owned by paymentService, but declaring it here as well keeps the
 * consumer working on a fresh broker before paymentService has published
 * anything. Creating an already existing topic is a no-op.
 * <p>
 * The declaration must match the producer side: same partitions, replication
 * factor and retention, otherwise the first service to start would create a
 * topic with different settings.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic createPaymentTopic(
            @Value("${app.kafka.topics.create-payment}") String topic,
            @Value("${app.kafka.topics.create-payment-partitions:1}") int partitions,
            @Value("${app.kafka.topics.create-payment-replicas:1}") int replicas,
            @Value("${app.kafka.topics.create-payment-retention-ms:604800000}") long retentionMs) {
        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicas)
                .config(TopicConfig.RETENTION_MS_CONFIG, Long.toString(retentionMs))
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .build();
    }
}

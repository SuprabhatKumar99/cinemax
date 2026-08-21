package com.cinemax.notification_service.config;

import java.util.Map;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import com.cinemax.notification_service.event.BookingCancelledEvent;
import com.cinemax.notification_service.event.BookingConfirmedEvent;
import com.cinemax.notification_service.event.PaymentFailedEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Kafka consumer configuration with:
 * - Manual offset acknowledgement (MANUAL_IMMEDIATE)
 * - Retry: 3 attempts with 2-second backoff
 * - Dead Letter Topic (DLT): failed messages go to {topic}.DLT
 *   for manual inspection without blocking the main consumer
 */
@Configuration
@EnableKafka
@Slf4j
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    // ------------------------------------------------------------------ //
    //  Shared consumer factory builder
    // ------------------------------------------------------------------ //

    // private <T> ConsumerFactory<String, T> consumerFactory(Class<T> valueType) {
    //     JsonDeserializer<T> deserializer = new JsonDeserializer<>(valueType);
    //     deserializer.addTrustedPackages("com.cinemax.*");
    //     deserializer.setUseTypeMapperForKey(false);

    //     return new DefaultKafkaConsumerFactory<>(
    //         Map.of(
    //             ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,  bootstrapServers,
    //             ConsumerConfig.GROUP_ID_CONFIG,           "notification-service",
    //             ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,  "earliest",
    //             ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
    //             ConsumerConfig.MAX_POLL_RECORDS_CONFIG,   10
    //         ),
    //         new StringDeserializer(),
    //         deserializer
    //     );
    // }
    private <T> ConsumerFactory<String, T> consumerFactory(Class<T> valueType) {

        JsonDeserializer<T> deserializer = new JsonDeserializer<>(valueType);

        deserializer.addTrustedPackages("com.cinemax.*");
        deserializer.setUseTypeHeaders(false);
        deserializer.setUseTypeMapperForKey(false);

        return new DefaultKafkaConsumerFactory<>(
            Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,  bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG,           "notification-service",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,  "earliest",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.MAX_POLL_RECORDS_CONFIG,   10
            ),
            new StringDeserializer(),
            deserializer
        );
    }

    // ------------------------------------------------------------------ //
    //  Error handler: retry 3× with 2s backoff, then publish to DLT
    // ------------------------------------------------------------------ //

    private DefaultErrorHandler errorHandler(KafkaTemplate<String, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        DefaultErrorHandler handler = new DefaultErrorHandler(
            recoverer,
            new FixedBackOff(2_000L, 3L)   // 2 sec interval, 3 retries
        );
        handler.setRetryListeners((record, ex, deliveryAttempt) ->
            log.warn("Retry {} for topic={}, key={}: {}",
                     deliveryAttempt, record.topic(), record.key(), ex.getMessage())
        );
        return handler;
    }

    // ------------------------------------------------------------------ //
    //  Per-event listener container factories
    // ------------------------------------------------------------------ //

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BookingConfirmedEvent>
    bookingConfirmedListenerFactory(KafkaTemplate<String, Object> kafkaTemplate) {
        return buildFactory(consumerFactory(BookingConfirmedEvent.class),
                            errorHandler(kafkaTemplate));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BookingCancelledEvent>
    bookingCancelledListenerFactory(KafkaTemplate<String, Object> kafkaTemplate) {
        return buildFactory(consumerFactory(BookingCancelledEvent.class),
                            errorHandler(kafkaTemplate));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, PaymentFailedEvent>
    paymentFailedListenerFactory(KafkaTemplate<String, Object> kafkaTemplate) {
        return buildFactory(consumerFactory(PaymentFailedEvent.class),
                            errorHandler(kafkaTemplate));
    }

    // ------------------------------------------------------------------ //
    //  Shared container factory builder
    // ------------------------------------------------------------------ //

    private <T> ConcurrentKafkaListenerContainerFactory<String, T> buildFactory(
            ConsumerFactory<String, T> cf, DefaultErrorHandler errorHandler) {

        ConcurrentKafkaListenerContainerFactory<String, T> factory =
            new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(cf);
        factory.getContainerProperties().setAckMode(
            ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        factory.setCommonErrorHandler(errorHandler);
        factory.setConcurrency(2);    // 2 threads per listener
        return factory;
    }
}

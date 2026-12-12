package com.innowise.orderservice.integration.payment;

import com.innowise.orderservice.event.CreatePaymentEvent;
import com.innowise.orderservice.service.OrderPaymentService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Consumes CREATE_PAYMENT events from paymentService. Messages are plain JSON
 * strings (the producer disables Kafka type headers), so the payload is parsed
 * explicitly. A malformed message is logged and skipped instead of being
 * retried forever; business/database errors are rethrown so Kafka's error
 * handler can retry them.
 */
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final OrderPaymentService orderPaymentService;

    @KafkaListener(
            topics = "${app.kafka.topics.create-payment}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void onCreatePayment(String payload) {
        CreatePaymentEvent event;
        try {
            event = objectMapper.readValue(payload, CreatePaymentEvent.class);
        } catch (Exception ex) {
            log.error("Skipping malformed CREATE_PAYMENT event: {}", payload, ex);
            return;
        }

        if (!CreatePaymentEvent.TYPE.equals(event.eventType())) {
            log.warn("Skipping unsupported event type '{}'", event.eventType());
            return;
        }

        if (!CreatePaymentEvent.VERSION.equals(event.eventVersion())) {
            log.warn("Skipping CREATE_PAYMENT {} with unsupported contract version '{}' (expected {})",
                    event.eventId(), event.eventVersion(), CreatePaymentEvent.VERSION);
            return;
        }

        orderPaymentService.applyPayment(event);
    }
}

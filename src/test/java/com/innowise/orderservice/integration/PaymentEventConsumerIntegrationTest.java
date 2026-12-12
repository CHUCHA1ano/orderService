package com.innowise.orderservice.integration;

import com.innowise.orderservice.event.CreatePaymentEvent;
import com.innowise.orderservice.event.PaymentStatus;
import com.innowise.orderservice.model.entity.Order;
import com.innowise.orderservice.model.entity.OrderStatus;
import com.innowise.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * End-to-end check of the Kafka consumer: an event published to the real broker
 * is consumed by the application and the order status in PostgreSQL changes.
 */
class PaymentEventConsumerIntegrationTest extends AbstractOrderIntegrationTest {

    @Autowired
    private OrderRepository orderRepository;

    @Value("${app.kafka.topics.create-payment}")
    private String topic;

    @Test
    void successEventMovesOrderToPaid() throws Exception {
        Order order = createNewOrder();

        publish(order.getId(), PaymentStatus.SUCCESS);

        awaitStatus(order.getId(), OrderStatus.PAID);
    }

    @Test
    void failedEventMovesOrderToCancelled() throws Exception {
        Order order = createNewOrder();

        publish(order.getId(), PaymentStatus.FAILED);

        awaitStatus(order.getId(), OrderStatus.CANCELLED);
    }

    @Test
    void duplicateEventDoesNotOverwriteFinalStatus() throws Exception {
        Order order = createNewOrder();

        publish(order.getId(), PaymentStatus.SUCCESS);
        awaitStatus(order.getId(), OrderStatus.PAID);

        publish(order.getId(), PaymentStatus.FAILED);
        // The second event is consumed and ignored because the order is no longer NEW.
        Thread.sleep(1500);

        assertEquals(OrderStatus.PAID, orderRepository.findById(order.getId()).orElseThrow().getStatus());
    }

    private Order createNewOrder() {
        return orderRepository.save(Order.builder()
                .userId(UUID.randomUUID())
                .status(OrderStatus.NEW)
                .totalPrice(new BigDecimal("10.00"))
                .build());
    }

    private void publish(UUID orderId, PaymentStatus status) throws Exception {
        CreatePaymentEvent event = new CreatePaymentEvent(
                CreatePaymentEvent.TYPE,
                UUID.randomUUID(),
                "payment-" + UUID.randomUUID(),
                orderId,
                UUID.randomUUID(),
                status,
                new BigDecimal("10.00"),
                Instant.now(),
                CreatePaymentEvent.VERSION);
        kafkaTemplate.send(topic, orderId.toString(), objectMapper.writeValueAsString(event))
                .get(10, TimeUnit.SECONDS);
    }

    private void awaitStatus(UUID orderId, OrderStatus expected) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        OrderStatus actual = null;
        while (System.nanoTime() < deadline) {
            actual = orderRepository.findById(orderId).map(Order::getStatus).orElse(null);
            if (actual == expected) {
                return;
            }
            Thread.sleep(200);
        }
        fail("Order " + orderId + " expected " + expected + " but was " + actual);
    }
}

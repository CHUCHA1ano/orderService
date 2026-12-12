package com.innowise.orderservice.service;

import com.innowise.orderservice.event.CreatePaymentEvent;
import com.innowise.orderservice.model.entity.Order;
import com.innowise.orderservice.model.entity.OrderStatus;
import com.innowise.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Applies a CREATE_PAYMENT event to the related order.
 * <p>
 * The operation is idempotent: a missing order is logged and ignored, and an
 * order that is no longer NEW is never overwritten. This makes duplicate
 * deliveries (at-least-once Kafka semantics) safe.
 */
@Service
@RequiredArgsConstructor
public class OrderPaymentService {

    private static final Logger log = LoggerFactory.getLogger(OrderPaymentService.class);

    private final OrderRepository orderRepository;

    @Transactional
    public void applyPayment(CreatePaymentEvent event) {
        if (event.status() == null) {
            log.warn("Payment event {} has no status, ignoring", event.eventId());
            return;
        }

        Optional<Order> found = orderRepository.findById(event.orderId());
        if (found.isEmpty()) {
            log.warn("Order {} from payment event {} was not found, ignoring",
                    event.orderId(), event.eventId());
            return;
        }

        Order order = found.get();
        if (order.getStatus() != OrderStatus.NEW) {
            log.info("Order {} is already {}, ignoring duplicate payment event {}",
                    order.getId(), order.getStatus(), event.eventId());
            return;
        }

        OrderStatus target = switch (event.status()) {
            case SUCCESS -> OrderStatus.PAID;
            case FAILED -> OrderStatus.CANCELLED;
        };
        order.setStatus(target);
        orderRepository.save(order);
        log.info("Order {} moved to {} by payment {} ({})",
                order.getId(), target, event.paymentId(), event.status());
    }
}

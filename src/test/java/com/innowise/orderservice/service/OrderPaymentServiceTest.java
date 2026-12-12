package com.innowise.orderservice.service;

import com.innowise.orderservice.event.CreatePaymentEvent;
import com.innowise.orderservice.event.PaymentStatus;
import com.innowise.orderservice.model.entity.Order;
import com.innowise.orderservice.model.entity.OrderStatus;
import com.innowise.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderPaymentServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderPaymentService orderPaymentService;

    private CreatePaymentEvent event(UUID orderId, PaymentStatus status) {
        return new CreatePaymentEvent(CreatePaymentEvent.TYPE, UUID.randomUUID(),
                "payment-1", orderId, UUID.randomUUID(), status,
                new BigDecimal("10.00"), Instant.now(), CreatePaymentEvent.VERSION);
    }

    private Order order(OrderStatus status) {
        return Order.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(status)
                .totalPrice(new BigDecimal("10.00"))
                .build();
    }

    @Test
    void successMovesNewOrderToPaid() {
        Order order = order(OrderStatus.NEW);
        when(orderRepository.findById(order.getId()))
                .thenReturn(Optional.of(order));

        orderPaymentService.applyPayment(event(order.getId(), PaymentStatus.SUCCESS));

        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void failedMovesNewOrderToCancelled() {
        Order order = order(OrderStatus.NEW);
        when(orderRepository.findById(order.getId()))
                .thenReturn(Optional.of(order));

        orderPaymentService.applyPayment(event(order.getId(), PaymentStatus.FAILED));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void missingOrderIsIgnored() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        orderPaymentService.applyPayment(event(orderId, PaymentStatus.SUCCESS));

        verify(orderRepository, never()).save(any());
    }

    @Test
    void alreadyPaidOrderIsNotOverwritten() {
        Order order = order(OrderStatus.PAID);
        when(orderRepository.findById(order.getId()))
                .thenReturn(Optional.of(order));

        orderPaymentService.applyPayment(event(order.getId(), PaymentStatus.FAILED));

        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancelledOrderIsNotOverwritten() {
        Order order = order(OrderStatus.CANCELLED);
        when(orderRepository.findById(order.getId()))
                .thenReturn(Optional.of(order));

        orderPaymentService.applyPayment(event(order.getId(), PaymentStatus.SUCCESS));

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void nullStatusIsIgnoredWithoutLoadingTheOrder() {
        orderPaymentService.applyPayment(event(UUID.randomUUID(), null));

        verifyNoInteractions(orderRepository);
    }
}

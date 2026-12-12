package com.innowise.orderservice.controller;

import com.innowise.orderservice.exception.InactiveUserException;
import com.innowise.orderservice.exception.OrderNotFoundException;
import com.innowise.orderservice.integration.user.UserServiceClient;
import com.innowise.orderservice.integration.user.dto.UserDto;
import com.innowise.orderservice.model.dto.OrderPaymentInfoDto;
import com.innowise.orderservice.model.entity.Order;
import com.innowise.orderservice.model.entity.OrderStatus;
import com.innowise.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternalOrderControllerTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserServiceClient userServiceClient;

    @InjectMocks
    private InternalOrderController controller;

    private static Order order(UUID id, UUID userId) {
        return Order.builder()
                .id(id)
                .userId(userId)
                .status(OrderStatus.NEW)
                .totalPrice(new BigDecimal("10.00"))
                .build();
    }

    @Test
    void returnsPaymentInfoForActiveOwner() {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order(orderId, userId)));
        when(userServiceClient.getUserById(userId))
                .thenReturn(new UserDto(userId, "John", "Doe", "john@example.com", true));

        OrderPaymentInfoDto result = controller.getById(orderId);

        assertEquals(orderId, result.id());
        assertEquals(userId, result.userId());
        assertEquals(OrderStatus.NEW, result.status());
        assertEquals(new BigDecimal("10.00"), result.totalPrice());
    }

    @Test
    void rejectsInactiveOwner() {
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order(orderId, userId)));
        when(userServiceClient.getUserById(userId))
                .thenReturn(new UserDto(userId, "John", "Doe", "john@example.com", false));

        assertThrows(InactiveUserException.class, () -> controller.getById(orderId));
    }

    @Test
    void missingOrderIsNotFoundAndDoesNotCallUserService() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findById(orderId)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> controller.getById(orderId));
        verify(userServiceClient, never()).getUserById(org.mockito.ArgumentMatchers.any());
    }
}

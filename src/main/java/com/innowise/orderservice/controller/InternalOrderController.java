package com.innowise.orderservice.controller;

import com.innowise.orderservice.exception.InactiveUserException;
import com.innowise.orderservice.exception.OrderNotFoundException;
import com.innowise.orderservice.integration.user.UserServiceClient;
import com.innowise.orderservice.integration.user.dto.UserDto;
import com.innowise.orderservice.model.dto.OrderPaymentInfoDto;
import com.innowise.orderservice.model.entity.Order;
import com.innowise.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Internal API used by other services (paymentService) to validate an order
 * before accepting a payment. It is protected by {@code X-Internal-Api-Key},
 * not by a user JWT, and is not exposed through the gateway.
 * <p>
 * The owner's profile is checked as well: a deactivated user must not be able
 * to pay, even with a token that is still valid.
 */
@RestController
@RequestMapping("/api/internal/orders")
@RequiredArgsConstructor
public class InternalOrderController {

    private final OrderRepository orderRepository;
    private final UserServiceClient userServiceClient;

    @GetMapping("/{id}")
    public OrderPaymentInfoDto getById(@PathVariable UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + id));

        UserDto owner = userServiceClient.getUserById(order.getUserId());
        if (!Boolean.TRUE.equals(owner.active())) {
            throw new InactiveUserException("Order owner is inactive");
        }

        return new OrderPaymentInfoDto(
                order.getId(),
                order.getUserId(),
                order.getStatus(),
                order.getTotalPrice());
    }
}

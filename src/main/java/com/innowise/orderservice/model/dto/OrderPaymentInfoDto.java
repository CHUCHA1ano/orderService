package com.innowise.orderservice.model.dto;

import com.innowise.orderservice.model.entity.OrderStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Minimal order view for service-to-service calls (paymentService validates a
 * payment against it). It intentionally contains no user profile and no items:
 * the caller only needs the owner id, status and total. The endpoint performs
 * a separate lightweight active-user check.
 */
public record OrderPaymentInfoDto(
        UUID id,
        UUID userId,
        OrderStatus status,
        BigDecimal totalPrice) {
}

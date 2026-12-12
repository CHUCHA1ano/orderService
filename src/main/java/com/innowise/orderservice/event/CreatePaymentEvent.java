package com.innowise.orderservice.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Mirror of the event published by paymentService. The JSON contract is shared
 * between the two services, so field names and types must stay in sync.
 *
 * @param eventType fixed {@link #TYPE}
 * @param eventId   unique id of the event, useful for deduplication and tracing
 * @param paymentId id of the stored payment document
 * @param orderId   order the payment belongs to
 * @param eventVersion contract version; must match {@link #VERSION}
 */
public record CreatePaymentEvent(
        String eventType,
        UUID eventId,
        String paymentId,
        UUID orderId,
        UUID userId,
        PaymentStatus status,
        BigDecimal paymentAmount,
        Instant timestamp,
        String eventVersion) {

    public static final String TYPE = "CREATE_PAYMENT";
    public static final String VERSION = "1.0";
}

package com.innowise.orderservice.integration.payment;

import com.innowise.orderservice.event.CreatePaymentEvent;
import com.innowise.orderservice.event.PaymentStatus;
import com.innowise.orderservice.service.OrderPaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentEventConsumerTest {

    private static final String PAYLOAD = "{\"eventType\":\"CREATE_PAYMENT\"}";

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private OrderPaymentService orderPaymentService;

    @InjectMocks
    private PaymentEventConsumer consumer;

    private CreatePaymentEvent event(String eventType) {
        return new CreatePaymentEvent(eventType, UUID.randomUUID(), "payment-1",
                UUID.randomUUID(), UUID.randomUUID(), PaymentStatus.SUCCESS,
                new BigDecimal("10.00"), Instant.now(), CreatePaymentEvent.VERSION);
    }

    @Test
    void validEventIsDelegatedToTheService() {
        CreatePaymentEvent event = event(CreatePaymentEvent.TYPE);
        when(objectMapper.readValue(PAYLOAD, CreatePaymentEvent.class)).thenReturn(event);

        consumer.onCreatePayment(PAYLOAD);

        verify(orderPaymentService).applyPayment(event);
    }

    @Test
    void malformedEventIsSkipped() {
        when(objectMapper.readValue(eq(PAYLOAD), eq(CreatePaymentEvent.class)))
                .thenThrow(new IllegalStateException("bad json"));

        consumer.onCreatePayment(PAYLOAD);

        verify(orderPaymentService, never()).applyPayment(any());
    }

    @Test
    void unsupportedEventTypeIsSkipped() {
        when(objectMapper.readValue(PAYLOAD, CreatePaymentEvent.class))
                .thenReturn(event("SOMETHING_ELSE"));

        consumer.onCreatePayment(PAYLOAD);

        verify(orderPaymentService, never()).applyPayment(any());
    }
}

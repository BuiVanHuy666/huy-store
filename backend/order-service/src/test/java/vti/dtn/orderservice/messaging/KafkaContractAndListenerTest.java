package vti.dtn.orderservice.messaging;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vti.dtn.orderservice.config.OrderEvent;
import vti.dtn.orderservice.config.PaymentEvent;
import vti.dtn.orderservice.services.OrderService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class KafkaContractAndListenerTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void orderEventSerializesAndDeserializesTypeDiscriminator() {
        OrderEvent event = new OrderEvent.PaymentRequested(
                UUID.randomUUID(), UUID.randomUUID(), "user-1", new BigDecimal("150000"), Instant.now());

        String payload = json.writeValueAsString(event);
        assertTrue(payload.contains("\"type\":\"PaymentRequested\""), payload);

        OrderEvent parsed = json.readValue(payload, OrderEvent.class);
        OrderEvent.PaymentRequested req = assertInstanceOf(OrderEvent.PaymentRequested.class, parsed);
        assertEquals(event.orderId(), req.orderId());
        assertEquals(new BigDecimal("150000"), req.amount());
    }

    @Test
    void paymentEventListenerDispatchesSucceededAndFailed() {
        OrderService orderService = mock(OrderService.class);
        PaymentEventListener listener = new PaymentEventListener(orderService, json);
        UUID orderId = UUID.randomUUID();

        String okJson = json.writeValueAsString(new PaymentEvent.PaymentSucceeded(
                UUID.randomUUID(), orderId, "user-1", new BigDecimal("1000"), new BigDecimal("9000"), Instant.now()));
        listener.onPaymentEvent(okJson);
        verify(orderService).markPaid(orderId, new BigDecimal("1000"));

        String failJson = json.writeValueAsString(new PaymentEvent.PaymentFailed(
                UUID.randomUUID(), orderId, "user-1", "Insufficient balance", Instant.now()));
        listener.onPaymentEvent(failJson);
        verify(orderService).markPaymentFailed(orderId, "Insufficient balance");
    }
}

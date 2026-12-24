package vti.dtn.paymentservice.messaging;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vti.dtn.paymentservice.events.OrderEvent;
import vti.dtn.paymentservice.events.PaymentEvent;
import vti.dtn.paymentservice.services.WalletService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderEventListenerTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void processesPaymentRequestedAndIgnoresOtherOrderEvents() {
        WalletService walletService = mock(WalletService.class);
        PaymentEventPublisher publisher = mock(PaymentEventPublisher.class);
        OrderEventListener listener = new OrderEventListener(walletService, publisher, json);

        String placedJson = json.writeValueAsString(new OrderEvent.OrderPlaced(
                UUID.randomUUID(), UUID.randomUUID(), "user-1", "Huy", new BigDecimal("1000"), 1, Instant.now()));
        listener.onOrderEvent(placedJson);
        verify(walletService, never()).pay(any());

        UUID orderId = UUID.randomUUID();
        OrderEvent.PaymentRequested req = new OrderEvent.PaymentRequested(
                UUID.randomUUID(), orderId, "user-1", new BigDecimal("1000"), Instant.now());
        PaymentEvent.PaymentSucceeded ok = new PaymentEvent.PaymentSucceeded(
                UUID.randomUUID(), orderId, "user-1", new BigDecimal("1000"), new BigDecimal("9000"), Instant.now());
        when(walletService.pay(req)).thenReturn(Optional.of(ok));

        listener.onOrderEvent(json.writeValueAsString(req));
        verify(walletService).pay(req);
        verify(publisher).publish(ok);
    }
}

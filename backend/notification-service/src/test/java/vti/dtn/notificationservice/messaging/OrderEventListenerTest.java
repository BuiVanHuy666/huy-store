package vti.dtn.notificationservice.messaging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import vti.dtn.notificationservice.entities.Notification;
import vti.dtn.notificationservice.events.OrderEvent;
import vti.dtn.notificationservice.repositories.NotificationRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderEventListenerTest {

    @Mock
    private NotificationRepository notifications;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void savesNotificationsForOrderLifecycleEvents() {
        OrderEventListener listener = new OrderEventListener(notifications, json);
        UUID eventId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(notifications.existsByEventId(eventId)).thenReturn(false);

        String payload = json.writeValueAsString(new OrderEvent.OrderPaid(
                eventId, orderId, "user-1", "Huy", new BigDecimal("500000"), Instant.now()));
        listener.onOrderEvent(payload);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(captor.capture());
        Notification saved = captor.getValue();
        assertEquals("ORDER_PAID", saved.getType());
        assertEquals(orderId, saved.getOrderId());
    }

    @Test
    void ignoresPaymentRequestedAndDuplicateEvents() {
        OrderEventListener listener = new OrderEventListener(notifications, json);

        String reqPayload = json.writeValueAsString(new OrderEvent.PaymentRequested(
                UUID.randomUUID(), UUID.randomUUID(), "user-1", new BigDecimal("500000"), Instant.now()));
        listener.onOrderEvent(reqPayload);
        verify(notifications, never()).save(any());

        UUID duplicateId = UUID.randomUUID();
        when(notifications.existsByEventId(duplicateId)).thenReturn(true);
        String dupPayload = json.writeValueAsString(new OrderEvent.OrderPlaced(
                duplicateId, UUID.randomUUID(), "user-1", "Huy", new BigDecimal("500000"), 1, Instant.now()));
        listener.onOrderEvent(dupPayload);
        verify(notifications, never()).save(any());
    }
}

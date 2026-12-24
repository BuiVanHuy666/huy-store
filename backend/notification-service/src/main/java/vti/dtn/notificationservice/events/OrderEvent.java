package vti.dtn.notificationservice.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = OrderEvent.OrderPlaced.class, name = "OrderPlaced"),
        @JsonSubTypes.Type(value = OrderEvent.PaymentRequested.class, name = "PaymentRequested"),
        @JsonSubTypes.Type(value = OrderEvent.OrderPaid.class, name = "OrderPaid"),
        @JsonSubTypes.Type(value = OrderEvent.OrderPaymentFailed.class, name = "OrderPaymentFailed")
})
public sealed interface OrderEvent {

    UUID eventId();

    UUID orderId();

    String userId();

    Instant occurredAt();

    record OrderPlaced(UUID eventId, UUID orderId, String userId, String username, BigDecimal totalAmount,
                       int itemCount, Instant occurredAt) implements OrderEvent {
    }

    record PaymentRequested(UUID eventId, UUID orderId, String userId, BigDecimal amount,
                            Instant occurredAt) implements OrderEvent {
    }

    record OrderPaid(UUID eventId, UUID orderId, String userId, String username, BigDecimal amount,
                     Instant occurredAt) implements OrderEvent {
    }

    record OrderPaymentFailed(UUID eventId, UUID orderId, String userId, String username, String reason,
                              Instant occurredAt) implements OrderEvent {
    }
}

package vti.dtn.notificationservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import vti.dtn.notificationservice.entities.Notification;
import vti.dtn.notificationservice.events.OrderEvent;
import vti.dtn.notificationservice.events.Topics;
import vti.dtn.notificationservice.repositories.NotificationRepository;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Lang nghe su kien don hang tu order-service va luu thong bao cho user.
 */
@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);
    private static final NumberFormat VND_FORMAT = NumberFormat.getIntegerInstance(Locale.of("vi", "VN"));

    private final NotificationRepository notifications;
    private final JsonMapper json;

    public OrderEventListener(NotificationRepository notifications, JsonMapper json) {
        this.notifications = notifications;
        this.json = json;
    }

    @KafkaListener(topics = Topics.ORDER_EVENTS)
    @Transactional
    public void onOrderEvent(String message) {
        OrderEvent event = json.readValue(message, OrderEvent.class);
        if (event instanceof OrderEvent.PaymentRequested) {
            return;
        }
        if (notifications.existsByEventId(event.eventId())) {
            log.warn("Duplicate event {}, skipping notification", event.eventId());
            return;
        }

        Notification notification = switch (event) {
            case OrderEvent.OrderPlaced e -> new Notification(
                    e.userId(),
                    e.orderId(),
                    "ORDER_PLACED",
                    "Đặt hàng thành công",
                    "Đơn hàng " + shortId(e.orderId()) + " (" + e.itemCount() + " sản phẩm, tổng "
                            + formatVnd(e.totalAmount()) + ") đã được tạo.",
                    e.eventId());
            case OrderEvent.OrderPaid e -> new Notification(
                    e.userId(),
                    e.orderId(),
                    "ORDER_PAID",
                    "Thanh toán thành công",
                    "Đơn hàng " + shortId(e.orderId()) + " đã được thanh toán " + formatVnd(e.amount()) + ".",
                    e.eventId());
            case OrderEvent.OrderPaymentFailed e -> new Notification(
                    e.userId(),
                    e.orderId(),
                    "PAYMENT_FAILED",
                    "Thanh toán thất bại",
                    "Đơn hàng " + shortId(e.orderId()) + " chưa thể thanh toán: " + e.reason(),
                    e.eventId());
            case OrderEvent.PaymentRequested ignored -> throw new IllegalStateException("Unreachable");
        };

        notifications.save(notification);
        log.info("Saved {} notification for user {} order {}", notification.getType(), event.userId(), event.orderId());
    }

    private static String shortId(java.util.UUID id) {
        return "#" + id.toString().substring(0, 8);
    }

    private static String formatVnd(java.math.BigDecimal amount) {
        return VND_FORMAT.format(amount) + " đ";
    }
}

package vti.dtn.orderservice.entities.order;

import java.util.Set;

/**
 * <pre>
 *  POST /api/orders           POST /api/orders/{id}/payment        Kafka: PaymentSucceeded
 *  ----------------> PENDING_PAYMENT ----------> PAYMENT_PROCESSING ----------> PAID
 *                                                       |   ^
 *                               Kafka: PaymentFailed    v   |  thanh toan lai (sau khi nap tien)
 *                                                  PAYMENT_FAILED
 * </pre>
 */
public enum OrderStatus {
    PENDING_PAYMENT,
    PAYMENT_PROCESSING,
    PAID,
    PAYMENT_FAILED;

    /**
     * Kiểm tra xem trạng thái hiện tại có được phép chuyển sang trạng thái {@code next} hay không.
     *
     * @param next trạng thái đích cần chuyển tới
     * @return {@code true} nếu chuyển trạng thái hợp lệ
     */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case PENDING_PAYMENT, PAYMENT_FAILED -> next == PAYMENT_PROCESSING;
            case PAYMENT_PROCESSING -> Set.of(PAID, PAYMENT_FAILED).contains(next);
            case PAID -> false;
        };
    }
}

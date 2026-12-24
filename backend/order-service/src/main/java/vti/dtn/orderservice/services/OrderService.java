package vti.dtn.orderservice.services;

import vti.dtn.orderservice.dtos.responses.OrderResponse;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ đặt hàng, thanh toán và tra cứu đơn hàng.
 */
public interface OrderService {

    /**
     * Tạo đơn hàng mới từ toàn bộ giỏ hàng hiện tại của user rồi xoá giỏ trong cùng transaction.
     *
     * @param userId   ID của user
     * @param username tên hiển thị của user
     * @return đơn hàng vừa tạo ở trạng thái {@code PENDING_PAYMENT}
     */
    OrderResponse checkout(String userId, String username);

    /**
     * Lấy tối đa 50 đơn hàng mới nhất của user.
     *
     * @param userId ID của user
     * @return danh sách đơn hàng của user
     */
    List<OrderResponse> findMyOrders(String userId);

    /**
     * Tìm một đơn hàng thuộc sở hữu của user hiện tại; ném HTTP 404 nếu không tồn tại hoặc là đơn của người khác.
     *
     * @param userId  ID của user
     * @param orderId ID đơn hàng
     * @return thông tin đơn hàng
     */
    OrderResponse findMyOrder(String userId, UUID orderId);

    /**
     * Chuyển đơn hàng sang {@code PAYMENT_PROCESSING} để bắt đầu thanh toán (hoặc thanh toán lại sau {@code PAYMENT_FAILED}).
     *
     * @param orderId ID đơn hàng
     * @param userId  ID của user sở hữu đơn
     * @return đơn hàng sau khi chuyển trạng thái
     */
    OrderResponse requestPayment(UUID orderId, String userId);

    /**
     * Lấy tối đa 100 đơn hàng mới nhất của tất cả user (dành cho admin).
     *
     * @return danh sách đơn hàng mới nhất
     */
    List<OrderResponse> findAll();

    /**
     * Đánh dấu đơn hàng đã thanh toán thành công (khi nhận {@code PaymentSucceeded} từ Kafka).
     */
    void markPaid(UUID orderId, BigDecimal amount);

    /**
     * Đánh dấu đơn hàng thanh toán thất bại kèm lý do (khi nhận {@code PaymentFailed} từ Kafka).
     */
    void markPaymentFailed(UUID orderId, String reason);
}

package vti.dtn.orderservice.dtos.responses;

import vti.dtn.orderservice.entities.order.Order;
import vti.dtn.orderservice.entities.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Thông tin chi tiết một đơn hàng trả về cho client.
 *
 * @param id            ID đơn hàng
 * @param userId        ID người đặt
 * @param username      tên hiển thị của người đặt
 * @param status        trạng thái hiện tại của đơn hàng
 * @param totalAmount   tổng tiền đơn hàng (VND)
 * @param failureReason lý do thanh toán thất bại (nếu có)
 * @param items         danh sách dòng sản phẩm trong đơn
 * @param createdAt     thời điểm tạo đơn
 * @param updatedAt     thời điểm cập nhật gần nhất
 */
public record OrderResponse(
        UUID id,
        String userId,
        String username,
        OrderStatus status,
        BigDecimal totalAmount,
        String failureReason,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {

    /**
     * Chuyển đổi entity {@link Order} cùng danh sách {@code items} sang {@link OrderResponse}.
     *
     * @param order entity đơn hàng
     * @return DTO tương ứng
     */
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                order.getUsername(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getFailureReason(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}

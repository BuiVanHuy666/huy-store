package vti.dtn.orderservice.dtos.responses;

import vti.dtn.orderservice.entities.order.OrderItem;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Một dòng sản phẩm trong đơn hàng trả về cho client.
 *
 * @param productId   ID sản phẩm
 * @param productName tên sản phẩm (snapshot tại thời điểm đặt hàng)
 * @param unitPrice   đơn giá tại thời điểm đặt hàng (VND)
 * @param quantity    số lượng đặt
 * @param lineTotal   thành tiền của dòng ({@code unitPrice * quantity})
 */
public record OrderItemResponse(
        UUID productId,
        String productName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
) {

    /**
     * Chuyển đổi entity {@link OrderItem} sang {@link OrderItemResponse}.
     *
     * @param item entity dòng đơn hàng
     * @return DTO tương ứng
     */
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getProductId(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.lineTotal()
        );
    }
}

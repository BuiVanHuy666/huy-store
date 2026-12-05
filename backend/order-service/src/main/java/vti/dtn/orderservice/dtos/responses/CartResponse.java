package vti.dtn.orderservice.dtos.responses;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gio hang cua user hien tai.
 *
 * @param items         cac san pham trong gio, theo thu tu them vao
 * @param total         tong tien cua cac san pham con ban (available = true)
 */
public record CartResponse(
        List<CartItemResponse> items,
        @Schema(description = "Tổng tiền (chỉ tính sản phẩm còn bán)")
        BigDecimal total
) {
}
